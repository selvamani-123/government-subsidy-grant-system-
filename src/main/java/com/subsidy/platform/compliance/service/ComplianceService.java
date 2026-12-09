package com.subsidy.platform.compliance.service;

import com.subsidy.platform.compliance.dto.SubmissionResponse;
import com.subsidy.platform.compliance.dto.SubmitProofRequest;
import com.subsidy.platform.compliance.dto.VerifyProofRequest;
import com.subsidy.platform.compliance.entity.ComplianceSubmission;
import com.subsidy.platform.compliance.entity.SubmissionStatus;
import com.subsidy.platform.compliance.repository.ComplianceSubmissionRepository;
import com.subsidy.platform.disbursement.dto.InstallmentResponse;
import com.subsidy.platform.disbursement.entity.DisbursementInstallment;
import com.subsidy.platform.disbursement.entity.InstallmentStatus;
import com.subsidy.platform.disbursement.entity.ReleaseCondition;
import com.subsidy.platform.disbursement.repository.DisbursementInstallmentRepository;
import com.subsidy.platform.intake.entity.Application;
import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.intake.repository.ApplicationRepository;
import com.subsidy.platform.intake.service.WorkflowService;
import com.subsidy.platform.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class ComplianceService {

    private final ComplianceSubmissionRepository repository;
    private final DisbursementInstallmentRepository installmentRepository;
    private final ApplicationRepository applicationRepository;
    private final WorkflowService workflowService;
    private final CurrentUser currentUser;

    public ComplianceService(ComplianceSubmissionRepository repository,
                             DisbursementInstallmentRepository installmentRepository,
                             ApplicationRepository applicationRepository,
                             WorkflowService workflowService,
                             CurrentUser currentUser) {
        this.repository = repository;
        this.installmentRepository = installmentRepository;
        this.applicationRepository = applicationRepository;
        this.workflowService = workflowService;
        this.currentUser = currentUser;
    }

    /** Beneficiary sends proof for an installment that is waiting for it. */
    @Transactional
    public SubmissionResponse submit(Long installmentId, SubmitProofRequest request) {
        DisbursementInstallment inst = findInstallment(installmentId);
        Application app = findApplication(inst.getApplicationId());
        currentUser.checkDistrict(app.getDistrictId());

        if (inst.getReleaseCondition() == ReleaseCondition.ON_APPROVAL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This installment does not need proof");
        }
        if (inst.getStatus() != InstallmentStatus.PLANNED && inst.getStatus() != InstallmentStatus.SUSPENDED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Proof can only be sent for a PLANNED or SUSPENDED installment (status: " + inst.getStatus() + ")");
        }
        if (app.getStatus() != ApplicationStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Application is not approved (status: " + app.getStatus() + ")");
        }

        boolean earlierUnpaid = installmentRepository
                .findByApplicationIdOrderByInstallmentNoAsc(inst.getApplicationId()).stream()
                .anyMatch(o -> o.getInstallmentNo() < inst.getInstallmentNo()
                        && o.getStatus() != InstallmentStatus.PAID);
        if (earlierUnpaid) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Earlier installments must be paid first");
        }

        if (repository.existsByInstallmentIdAndStatus(installmentId, SubmissionStatus.SUBMITTED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Proof for this installment is already waiting for review");
        }

        ComplianceSubmission saved = repository.save(new ComplianceSubmission(installmentId,
                inst.getApplicationId(), request.description().trim(), request.documentRef().trim()));

        workflowService.record(app.getId(), app.getStatus(), app.getStatus(), null,
                "Proof submitted for installment " + inst.getInstallmentNo()
                        + " (" + inst.getReleaseCondition() + "): " + saved.getDocumentRef());

        return SubmissionResponse.from(saved);
    }

    /** Officer accepts or rejects the proof. Accepting makes the installment READY to pay. */
    @Transactional
    public SubmissionResponse verify(Long submissionId, VerifyProofRequest request) {
        ComplianceSubmission sub = repository.findById(submissionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Submission not found: " + submissionId));

        Application app = findApplication(sub.getApplicationId());
        currentUser.checkDistrict(app.getDistrictId());

        if (sub.getStatus() != SubmissionStatus.SUBMITTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Submission was already reviewed (status: " + sub.getStatus() + ")");
        }

        DisbursementInstallment inst = findInstallment(sub.getInstallmentId());
        String comment = request.comment().trim();
        String note;

        if (request.accepted()) {
            boolean wasSuspended = inst.getStatus() == InstallmentStatus.SUSPENDED;
            sub.review(SubmissionStatus.VERIFIED, currentUser.id(), comment);
            inst.setStatus(InstallmentStatus.READY);
            inst.setDueDate(LocalDate.now());
            installmentRepository.save(inst);
            note = "Proof VERIFIED for installment " + inst.getInstallmentNo() + ": " + comment
                    + (wasSuspended ? " (was SUSPENDED, reinstated by officer)" : "")
                    + " - installment now READY";
        } else {
            sub.review(SubmissionStatus.REJECTED, currentUser.id(), comment);
            note = "Proof REJECTED for installment " + inst.getInstallmentNo() + ": " + comment;
        }
        repository.save(sub);

        workflowService.record(app.getId(), app.getStatus(), app.getStatus(), null, note);
        return SubmissionResponse.from(sub);
    }

    /** Flags (never rejects) installments whose proof deadline has passed. A human decides what happens next. */
    @Transactional
    public List<InstallmentResponse> suspendOverdue() {
        List<InstallmentResponse> suspended = new ArrayList<>();
        for (DisbursementInstallment inst : installmentRepository
                .findByStatusAndDueDateBefore(InstallmentStatus.PLANNED, LocalDate.now())) {

            // Proof sent in time but not yet reviewed is not the beneficiary's fault
            if (repository.existsByInstallmentIdAndStatus(inst.getId(), SubmissionStatus.SUBMITTED)) {
                continue;
            }

            inst.setStatus(InstallmentStatus.SUSPENDED);
            installmentRepository.save(inst);

            Application app = findApplication(inst.getApplicationId());
            workflowService.record(app.getId(), app.getStatus(), app.getStatus(), null,
                    "Installment " + inst.getInstallmentNo() + " SUSPENDED: proof deadline "
                            + inst.getDueDate() + " missed (needs officer decision)");
            suspended.add(InstallmentResponse.from(inst));
        }
        return suspended;
    }

    @Transactional(readOnly = true)
    public List<SubmissionResponse> list(Long applicationId) {
        Application app = findApplication(applicationId);
        currentUser.checkDistrict(app.getDistrictId());
        return repository.findByApplicationIdOrderBySubmittedAtAscIdAsc(applicationId)
                .stream().map(SubmissionResponse::from).toList();
    }

    private DisbursementInstallment findInstallment(Long id) {
        return installmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Installment not found: " + id));
    }

    private Application findApplication(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Application not found: " + id));
    }
}