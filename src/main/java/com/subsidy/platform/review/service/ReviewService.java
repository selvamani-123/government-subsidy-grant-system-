package com.subsidy.platform.review.service;

import com.subsidy.platform.budget.service.BudgetService;
import com.subsidy.platform.intake.entity.Application;
import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.intake.repository.ApplicationRepository;
import com.subsidy.platform.intake.service.WorkflowService;
import com.subsidy.platform.review.dto.CreateReviewRequest;
import com.subsidy.platform.review.dto.ReviewResponse;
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
public class ReviewService {

    private final ApprovalActionRepository repository;
    private final ApplicationRepository applicationRepository;
    private final WorkflowService workflowService;
    private final BudgetService budgetService;
    private final CurrentUser currentUser;

    public ReviewService(ApprovalActionRepository repository,
                         ApplicationRepository applicationRepository,
                         WorkflowService workflowService,
                         BudgetService budgetService,
                         CurrentUser currentUser) {
        this.repository = repository;
        this.applicationRepository = applicationRepository;
        this.workflowService = workflowService;
        this.budgetService = budgetService;
        this.currentUser = currentUser;
    }

    @Transactional
    public ReviewResponse decide(Long applicationId, CreateReviewRequest request) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Application not found: " + applicationId));

        currentUser.checkDistrict(app.getDistrictId());

        if (app.getStatus() != ApplicationStatus.DISTRICT_REVIEW) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Application is not waiting for district review (status: " + app.getStatus() + ")");
        }

        String comment = request.comment().trim();
        ApplicationStatus from = app.getStatus();
        ApplicationStatus newStatus;
        String historyNote;

        if (request.decision() == ReviewDecision.APPROVE) {
            boolean reserved = budgetService.reserve(
                    app.getSchemeId(), app.getDistrictId(), app.getAmountRequested());
            if (reserved) {
                newStatus = ApplicationStatus.FINANCE_REVIEW;
                historyNote = "District decision APPROVE: " + comment
                        + " (budget reserved: " + app.getAmountRequested() + ")";
            } else {
                newStatus = ApplicationStatus.ON_HOLD;
                historyNote = "District decision APPROVE: " + comment
                        + " (district budget not available, placed ON HOLD)";
            }
        } else if (request.decision() == ReviewDecision.RETURN) {
            newStatus = ApplicationStatus.RETURNED_FOR_CORRECTION;
            historyNote = "District decision RETURN: " + comment;
        } else {
            newStatus = ApplicationStatus.REJECTED;
            historyNote = "District decision REJECT: " + comment;
        }

        ApprovalAction saved = repository.save(new ApprovalAction(applicationId, currentUser.id(),
                ApprovalStage.DISTRICT, request.decision(), comment));

        app.setStatus(newStatus);
        applicationRepository.save(app);
        workflowService.record(applicationId, from, newStatus, null, historyNote);

        return ReviewResponse.from(saved, newStatus);
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> decisions(Long applicationId) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Application not found: " + applicationId));
        currentUser.checkDistrict(app.getDistrictId());
        return repository.findByApplicationIdOrderByDecidedAtAscIdAsc(applicationId)
                .stream().map(a -> ReviewResponse.from(a, app.getStatus())).toList();
    }
}