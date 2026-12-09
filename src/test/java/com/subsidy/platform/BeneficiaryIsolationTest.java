package com.subsidy.platform;

import com.subsidy.platform.intake.entity.Application;
import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.intake.entity.Beneficiary;
import com.subsidy.platform.intake.entity.BeneficiaryCategory;
import com.subsidy.platform.intake.entity.Gender;
import com.subsidy.platform.intake.repository.ApplicationRepository;
import com.subsidy.platform.intake.repository.BeneficiaryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
public class BeneficiaryIsolationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Autowired
    private BeneficiaryRepository beneficiaryRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    private Long benAId;
    private Long benBId;
    private Long appAId;
    private Long appBId;

    private static RequestPostProcessor beneficiaryJwt(Long uid, Long beneficiaryId) {
        return jwt().jwt(builder -> builder
                .claim("uid", uid)
                .claim("beneficiaryId", beneficiaryId)
                .claim("roles", List.of("BENEFICIARY")));
    }

    @BeforeEach
    void setupTestData() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        applicationRepository.deleteAll();
        beneficiaryRepository.deleteAll();

        // Create Beneficiary A
        Beneficiary benA = new Beneficiary();
        benA.setFullName("Aarav Sharma");
        benA.setDateOfBirth(LocalDate.of(1990, 1, 1));
        benA.setGender(Gender.MALE);
        benA.setPhone("9876543210");
        benA.setEmail("aarav@test.in");
        benA.setNationalIdHash("hash-aarav-sharma-12345");
        benA.setNationalIdLast4("1234");
        benA.setAddressLine("Pune Station Road");
        benA.setDistrictId(1L);
        benA.setCategory(BeneficiaryCategory.GENERAL);
        benA.setAnnualIncome(new BigDecimal("120000.00"));
        benA.setUserId(101L);
        benA = beneficiaryRepository.saveAndFlush(benA);
        benAId = benA.getId();

        // Create Beneficiary B
        Beneficiary benB = new Beneficiary();
        benB.setFullName("Bhavna Patel");
        benB.setDateOfBirth(LocalDate.of(1992, 5, 15));
        benB.setGender(Gender.FEMALE);
        benB.setPhone("9876543211");
        benB.setEmail("bhavna@test.in");
        benB.setNationalIdHash("hash-bhavna-patel-56789");
        benB.setNationalIdLast4("5678");
        benB.setAddressLine("Shivaji Nagar Pune");
        benB.setDistrictId(1L);
        benB.setCategory(BeneficiaryCategory.OBC);
        benB.setAnnualIncome(new BigDecimal("150000.00"));
        benB.setUserId(102L);
        benB = beneficiaryRepository.saveAndFlush(benB);
        benBId = benB.getId();

        // Create Application for Beneficiary A
        Application appA = new Application();
        appA.setApplicationNumber("APP-TEST-001");
        appA.setBeneficiaryId(benAId);
        appA.setSchemeId(1L);
        appA.setSchemeVersion(1);
        appA.setDistrictId(1L);
        appA.setStatus(ApplicationStatus.SUBMITTED);
        appA.setAmountRequested(new BigDecimal("50000.00"));
        appA.setSubmittedAt(Instant.now());
        appA = applicationRepository.saveAndFlush(appA);
        appAId = appA.getId();

        // Create Application for Beneficiary B
        Application appB = new Application();
        appB.setApplicationNumber("APP-TEST-002");
        appB.setBeneficiaryId(benBId);
        appB.setSchemeId(1L);
        appB.setSchemeVersion(1);
        appB.setDistrictId(1L);
        appB.setStatus(ApplicationStatus.SUBMITTED);
        appB.setAmountRequested(new BigDecimal("60000.00"));
        appB.setSubmittedAt(Instant.now());
        appB = applicationRepository.saveAndFlush(appB);
        appBId = appB.getId();
    }

    @Test
    @DisplayName("P0.1 Isolation: Beneficiary A accessing Beneficiary A profile succeeds (200 OK)")
    void testBeneficiaryAccessOwnProfile() throws Exception {
        mockMvc.perform(get("/api/beneficiaries/" + benAId)
                        .with(beneficiaryJwt(101L, benAId))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(benAId))
                .andExpect(jsonPath("$.fullName").value("Aarav Sharma"));
    }

    @Test
    @DisplayName("P0.1 IDOR Prevention: Beneficiary A accessing Beneficiary B profile is blocked (403 FORBIDDEN)")
    void testBeneficiaryCannotAccessOtherProfile() throws Exception {
        mockMvc.perform(get("/api/beneficiaries/" + benBId)
                        .with(beneficiaryJwt(101L, benAId))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("P0.1 Beneficiary Profile Endpoint: GET /api/beneficiaries/me returns caller's profile")
    void testGetMyProfile() throws Exception {
        mockMvc.perform(get("/api/beneficiaries/me")
                        .with(beneficiaryJwt(101L, benAId))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(benAId))
                .andExpect(jsonPath("$.fullName").value("Aarav Sharma"));
    }

    @Test
    @DisplayName("P0.1 Application IDOR: Beneficiary A accessing Beneficiary B application is blocked (403 FORBIDDEN)")
    void testBeneficiaryCannotAccessOtherApplication() throws Exception {
        mockMvc.perform(get("/api/applications/" + appBId)
                        .with(beneficiaryJwt(101L, benAId))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("P0.1 Application Scoping: GET /api/applications returns only Beneficiary A's applications")
    void testBeneficiaryApplicationListFiltered() throws Exception {
        mockMvc.perform(get("/api/applications")
                        .with(beneficiaryJwt(101L, benAId))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(appAId))
                .andExpect(jsonPath("$[0].applicationNumber").value("APP-TEST-001"));
    }

    @Test
    @DisplayName("P0.1 Document IDOR: Beneficiary A listing documents for Beneficiary B application is blocked (403 FORBIDDEN)")
    void testBeneficiaryCannotAccessOtherDocuments() throws Exception {
        mockMvc.perform(get("/api/applications/" + appBId + "/documents")
                        .with(beneficiaryJwt(101L, benAId))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }
}
