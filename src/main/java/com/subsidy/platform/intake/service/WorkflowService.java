package com.subsidy.platform.intake.service;

import com.subsidy.platform.intake.dto.WorkflowHistoryResponse;
import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.intake.entity.WorkflowHistory;
import com.subsidy.platform.intake.repository.ApplicationRepository;
import com.subsidy.platform.intake.repository.WorkflowHistoryRepository;
import com.subsidy.platform.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class WorkflowService {

    private final WorkflowHistoryRepository repository;
    private final ApplicationRepository applicationRepository;
    private final CurrentUser currentUser;

    public WorkflowService(WorkflowHistoryRepository repository,
                           ApplicationRepository applicationRepository,
                           CurrentUser currentUser) {
        this.repository = repository;
        this.applicationRepository = applicationRepository;
        this.currentUser = currentUser;
    }

    /** Records a status change. If no user is passed, the logged-in user is saved as "changed by". */
    @Transactional
    public void record(Long applicationId, ApplicationStatus from, ApplicationStatus to,
                       Long changedBy, String comment) {
        Long by = (changedBy != null) ? changedBy : currentUser.id();
        repository.save(new WorkflowHistory(applicationId, from, to, by, comment));
    }

    @Transactional(readOnly = true)
    public List<WorkflowHistoryResponse> history(Long applicationId) {
        if (!applicationRepository.existsById(applicationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Application not found: " + applicationId);
        }
        return repository.findByApplicationIdOrderByChangedAtAscIdAsc(applicationId)
                .stream().map(WorkflowHistoryResponse::from).toList();
    }
}