package com.subsidy.platform.finance.service;

import com.subsidy.platform.budget.service.BudgetService;
import com.subsidy.platform.disbursement.dto.InstallmentResponse;
import com.subsidy.platform.disbursement.service.DisbursementService;
import com.subsidy.platform.finance.dto.FinanceDecisionRequest;
import com.subsidy.platform.finance.dto.FinanceDecisionResponse;
import com.subsidy.platform.intake.entity.Application;
import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.intake.repository.ApplicationRepository;
import com.subsidy.platform.intake.service.WorkflowService;
import com.subsidy.platform.review.entity.ApprovalAction;
import com.subsidy.platform.review.entity.ApprovalStage;
import com.subsidy.platform.review.entity.ReviewDecision;
import com.subsidy.platform.review.repository.ApprovalActionRepository;
import com.subsidy.platform.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class FinanceService {

    private final ApplicationRepository applicationRepository;
    private final ApprovalActionRepository approvalActionRepository;
    private final WorkflowService workflowService;
    private final BudgetService budgetService;
    private final DisbursementService disbursementService;
    private final CurrentUser currentUser;

    public FinanceService(ApplicationRepository applicationRepository,
                          ApprovalActionRepository approvalActionRepository,
                          WorkflowService workflowService,
                          BudgetService budgetService,
                          DisbursementService disbursementService,
                          CurrentUser currentUser) {
        this.applicationRepository = applicationRepository;
        this.approvalActionRepository = approvalActionRepository;
        this.workflowService = workflowService;
        this.budgetService = budgetService;
        this.disbursementService = disbursementService;
        this.currentUser = currentUser;
    }

    @Transactional
    public FinanceDecisionResponse decide(Long applicationId, FinanceDecisionRequest request) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Application not found: " + applicationId));

        currentUser.checkDistrict(app.getDistrictId());

        if (app.getStatus() != ApplicationStatus.FINANCE_REVIEW) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Application is not waiting for finance review (status: " + app.getStatus() + ")");
        }

        if (request.decision() == ReviewDecision.RETURN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Finance can only APPROVE or REJECT");
        }

        // Separation of duties: the district approver cannot also release the money
        Long me = currentUser.id();
        boolean iApprovedAtDistrict = me != null && approvalActionRepository
                .findByApplicationIdOrderByDecidedAtAscIdAsc(applicationId).stream()
                .anyMatch(a -> a.getStage() == ApprovalStage.DISTRICT && me.equals(a.getOfficerId()));
        if (iApprovedAtDistrict) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Separation of duties: you reviewed this application at district level, "
                            + "so you cannot also sign off at finance level");
        }

        String comment = request.comment().trim();
        ApplicationStatus from = app.getStatus();
        ApplicationStatus newStatus;
        String historyNote;
        List<InstallmentResponse> installments = List.of();

        if (request.decision() == ReviewDecision.APPROVE) {
            // Reserved -> Committed, then build the payment plan
            budgetService.commit(app.getSchemeId(), app.getDistrictId(), app.getAmountRequested());
            installments = disbursementService.createSchedule(app);
            newStatus = ApplicationStatus.APPROVED;
            historyNote = "Finance decision APPROVE: " + comment
                    + " (budget committed: " + app.getAmountRequested()
                    + ", " + installments.size() + " installments planned)";
        } else {
            // Reserved -> back to available
            budgetService.release(app.getSchemeId(), app.getDistrictId(), app.getAmountRequested());
            newStatus = ApplicationStatus.REJECTED;
            historyNote = "Finance decision REJECT: " + comment
                    + " (reserved budget released: " + app.getAmountRequested() + ")";
        }

        ApprovalAction saved = approvalActionRepository.save(new ApprovalAction(applicationId,
                me, ApprovalStage.FINANCE, request.decision(), comment));

        app.setStatus(newStatus);
        applicationRepository.save(app);
        workflowService.record(applicationId, from, newStatus, null, historyNote);

        return FinanceDecisionResponse.from(saved, newStatus, installments);
    }
}