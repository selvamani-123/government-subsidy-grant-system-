package com.subsidy.platform.document;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
public class DocumentController {

    private final DocumentService service;

    public DocumentController(DocumentService service) {
        this.service = service;
    }

    @PostMapping(value = "/api/applications/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(@PathVariable Long id,
                                   @RequestParam String docType,
                                   @RequestParam("file") MultipartFile file) {
        return service.upload(id, docType, file);
    }

    @GetMapping("/api/applications/{id}/documents")
    public List<DocumentResponse> list(@PathVariable Long id) {
        return service.list(id);
    }

    @GetMapping("/api/documents/{docId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long docId) {
        DocumentService.Download d = service.download(docId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(d.meta().contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(d.meta().originalName(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(d.file());
    }
}