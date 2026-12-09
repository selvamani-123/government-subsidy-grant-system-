package com.subsidy.platform.document;

import com.subsidy.platform.intake.entity.Application;
import com.subsidy.platform.intake.repository.ApplicationRepository;
import com.subsidy.platform.intake.service.WorkflowService;
import com.subsidy.platform.security.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class DocumentService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Set<String> TYPES = Set.of("ID_PROOF", "LAND_RECORD", "BANK_PASSBOOK",
            "INCOME_CERTIFICATE", "CASTE_CERTIFICATE", "PHOTO", "PROOF_OF_WORK", "UTILISATION_CERTIFICATE", "OTHER");

    public record Download(DocumentResponse meta, Resource file) {
    }

    private static final RowMapper<DocumentResponse> MAPPER = (rs, i) -> new DocumentResponse(
            rs.getLong("id"), rs.getLong("application_id"), rs.getString("doc_type"),
            rs.getString("original_name"), rs.getString("content_type"), rs.getLong("size_bytes"),
            rs.getString("sha256"), rs.getObject("uploaded_by", Long.class),
            rs.getTimestamp("uploaded_at").toInstant());

    private static final String COLUMNS =
            "id, application_id, doc_type, original_name, content_type, size_bytes, sha256, uploaded_by, uploaded_at";

    private final JdbcTemplate jdbc;
    private final ApplicationRepository applicationRepository;
    private final CurrentUser currentUser;
    private final WorkflowService workflowService;
    private final Path root;

    public DocumentService(JdbcTemplate jdbc, ApplicationRepository applicationRepository,
                           CurrentUser currentUser, WorkflowService workflowService,
                           @Value("${app.upload-dir:uploads}") String uploadDir) throws IOException {
        this.jdbc = jdbc;
        this.applicationRepository = applicationRepository;
        this.currentUser = currentUser;
        this.workflowService = workflowService;
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    @Transactional
    public DocumentResponse upload(Long applicationId, String docType, MultipartFile file) {
        Application app = findApplication(applicationId);

        String type = docType == null ? "" : docType.trim().toUpperCase();
        if (!TYPES.contains(type)) {
            throw bad("Unknown document type: " + docType);
        }
        if (file == null || file.isEmpty()) {
            throw bad("Please choose a file to upload");
        }
        if (file.getSize() > MAX_BYTES) {
            throw bad("File is larger than 5 MB");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw bad("The file could not be read");
        }

        // Check the real content, not the file name
        String contentType = detect(bytes);
        if (contentType == null) {
            throw bad("Only PDF, JPG or PNG files are allowed");
        }
        String ext = switch (contentType) {
            case "application/pdf" -> ".pdf";
            case "image/png" -> ".png";
            default -> ".jpg";
        };

        String sha = sha256(bytes);
        LocalDate today = LocalDate.now();
        String key = today.getYear() + "/" + String.format("%02d", today.getMonthValue()) + "/" + UUID.randomUUID() + ext;
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) {
            throw bad("Invalid storage path");
        }

        try {
            Files.createDirectories(target.getParent());
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "The file could not be saved");
        }

        String name = cleanName(file.getOriginalFilename());
        try {
            Long id = jdbc.queryForObject(
                    "INSERT INTO application_document (application_id, doc_type, original_name, content_type, "
                            + "size_bytes, sha256, storage_key, uploaded_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                    Long.class, applicationId, type, name, contentType, (long) bytes.length, sha, key, currentUser.id());

            workflowService.record(app.getId(), app.getStatus(), app.getStatus(), null,
                    "Document uploaded: " + type + " (" + name + ")");

            return jdbc.queryForObject("SELECT " + COLUMNS + " FROM application_document WHERE id = ?", MAPPER, id);
        } catch (DuplicateKeyException e) {
            deleteQuietly(target);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This exact file is already uploaded for this application");
        } catch (RuntimeException e) {
            deleteQuietly(target);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> list(Long applicationId) {
        findApplication(applicationId);
        return jdbc.query("SELECT " + COLUMNS + " FROM application_document WHERE application_id = ? ORDER BY uploaded_at, id",
                MAPPER, applicationId);
    }

    @Transactional(readOnly = true)
    public Download download(Long documentId) {
        List<DocumentResponse> found = jdbc.query(
                "SELECT " + COLUMNS + " FROM application_document WHERE id = ?", MAPPER, documentId);
        if (found.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found: " + documentId);
        }
        DocumentResponse meta = found.get(0);
        findApplication(meta.applicationId()); // district check
        String key = jdbc.queryForObject("SELECT storage_key FROM application_document WHERE id = ?", String.class, documentId);
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root) || !Files.exists(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The stored file is missing");
        }
        return new Download(meta, new FileSystemResource(path));
    }

    private Application findApplication(Long id) {
        Application app = applicationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found: " + id));
        if (currentUser.hasRole("BENEFICIARY")) {
            currentUser.checkBeneficiary(app.getBeneficiaryId());
        }
        currentUser.checkDistrict(app.getDistrictId());
        return app;
    }

    /** Identifies PDF / PNG / JPEG by their first bytes. */
    private static String detect(byte[] b) {
        if (b.length >= 4 && b[0] == 0x25 && b[1] == 0x50 && b[2] == 0x44 && b[3] == 0x46) {
            return "application/pdf";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47) {
            return "image/png";
        }
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        return null;
    }

    private static String cleanName(String original) {
        String n = original == null ? "file" : original.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}\"]", "").trim();
        if (n.isEmpty()) {
            n = "file";
        }
        return n.length() > 200 ? n.substring(n.length() - 200) : n;
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void deleteQuietly(Path p) {
        try {
            Files.deleteIfExists(p);
        } catch (IOException ignored) {
            // nothing else to do
        }
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}