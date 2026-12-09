package com.subsidy.platform.verification.service;

import com.subsidy.platform.intake.entity.Application;
import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.intake.repository.ApplicationRepository;
import com.subsidy.platform.intake.service.WorkflowService;
import com.subsidy.platform.scoring.entity.AssessmentRouting;
import com.subsidy.platform.security.CurrentUser;
import com.subsidy.platform.verification.dto.CreateVerificationReportRequest;
import com.subsidy.platform.verification.dto.VerificationReportResponse;
import com.subsidy.platform.verification.dto.VerificationTaskResponse;
import com.subsidy.platform.verification.entity.TaskPriority;
import com.subsidy.platform.verification.entity.TaskStatus;
import com.subsidy.platform.verification.entity.VerificationReport;
import com.subsidy.platform.verification.entity.VerificationTask;
import com.subsidy.platform.verification.repository.VerificationReportRepository;
import com.subsidy.platform.verification.repository.VerificationTaskRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class VerificationService {

    // Interim value: the SRS does not say how many days a field visit may take
    private static final int FIELD_VISIT_DAYS = 7;

    private final VerificationTaskRepository taskRepository;
    private final VerificationReportRepository reportRepository;
    private final ApplicationRepository applicationRepository;
    private final WorkflowService workflowService;
    private final CurrentUser currentUser;

    public VerificationService(VerificationTaskRepository taskRepository,
                               VerificationReportRepository reportRepository,
                               ApplicationRepository applicationRepository,
                               WorkflowService workflowService,
                               CurrentUser currentUser) {
        this.taskRepository = taskRepository;
        this.reportRepository = reportRepository;
        this.applicationRepository = applicationRepository;
        this.workflowService = workflowService;
        this.currentUser = currentUser;
    }

    @Transactional
    public void routeToFieldVerification(Application app, AssessmentRouting routing) {
        TaskPriority priority = routing == AssessmentRouting.FAST_TRACK
                ? TaskPriority.HIGH : TaskPriority.NORMAL;

        taskRepository.save(new VerificationTask(app.getId(), app.getDistrictId(),
                priority, LocalDate.now().plusDays(FIELD_VISIT_DAYS)));

        app.setStatus(ApplicationStatus.FIELD_VERIFICATION);
        applicationRepository.save(app);

        workflowService.record(app.getId(), ApplicationStatus.ELIGIBILITY_SCORED,
                ApplicationStatus.FIELD_VERIFICATION, null,
                "Field visit task created (" + priority + " priority)");
    }

    /** Field officers see only tasks in their own district. */
    @Transactional(readOnly = true)
    public List<VerificationTaskResponse> listTasks(TaskStatus status) {
        Long myDistrict = currentUser.districtId();
        return taskRepository.findByStatusOrderByDueDate(status).stream()
                .filter(t -> myDistrict == null || myDistrict.equals(t.getDistrictId()))
                .map(VerificationTaskResponse::from)
                .toList();
    }

    @Transactional
    public VerificationReportResponse submitReport(Long taskId, CreateVerificationReportRequest request) {
        VerificationTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Verification task not found: " + taskId));

        currentUser.checkDistrict(task.getDistrictId());

        if (task.getStatus() != TaskStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This task is already " + task.getStatus());
        }

        Application app = applicationRepository.findById(task.getApplicationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Application not found: " + task.getApplicationId()));

        if (app.getStatus() != ApplicationStatus.FIELD_VERIFICATION) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Application is not waiting for field verification (status: " + app.getStatus() + ")");
        }

        boolean landMismatch = request.verifiedLandAcres() != null
                && app.getLandAreaAcres() != null
                && request.verifiedLandAcres().compareTo(app.getLandAreaAcres()) != 0;
        boolean contradicts = request.contradictsClaim() || landMismatch;

        Long officerId = currentUser.id();
        VerificationReport report = reportRepository.save(new VerificationReport(
                task.getId(), app.getId(), officerId,
                request.gpsLatitude(), request.gpsLongitude(),
                request.verifiedLandAcres(), request.findings().trim(), contradicts));

        task.markCompleted(officerId);
        taskRepository.save(task);

        app.setStatus(ApplicationStatus.DISTRICT_REVIEW);
        applicationRepository.save(app);

        workflowService.record(app.getId(), ApplicationStatus.FIELD_VERIFICATION,
                ApplicationStatus.DISTRICT_REVIEW, null,
                contradicts
                        ? "Field report submitted - CONTRADICTS the application, flagged for District Officer"
                        : "Field report submitted");

        return VerificationReportResponse.from(report, app.getLandAreaAcres());
    }

    @Transactional(readOnly = true)
    public VerificationReportResponse findReport(Long applicationId) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Application not found: " + applicationId));
        currentUser.checkDistrict(app.getDistrictId());
        VerificationReport report = reportRepository
                .findFirstByApplicationIdOrderBySubmittedAtDesc(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No field report found for application: " + applicationId));
        return VerificationReportResponse.from(report, app.getLandAreaAcres());
    }
}