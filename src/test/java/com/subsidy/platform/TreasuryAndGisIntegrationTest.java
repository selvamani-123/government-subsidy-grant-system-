package com.subsidy.platform;

import com.subsidy.platform.gis.DistrictGisService;
import com.subsidy.platform.gis.dto.DistrictGisTelemetryDto;
import com.subsidy.platform.treasury.TreasuryBatchService;
import com.subsidy.platform.treasury.dto.BankSettlementResultDto;
import com.subsidy.platform.treasury.dto.BankSettlementReturnDto;
import com.subsidy.platform.treasury.dto.SecurityDossierDto;
import com.subsidy.platform.treasury.dto.TreasuryBatchXmlDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
public class TreasuryAndGisIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Autowired
    private TreasuryBatchService treasuryBatchService;

    @Autowired
    private DistrictGisService districtGisService;

    @BeforeEach
    void setupMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("T1: Generate ISO 20022 pain.001.001.09 XML Batch and verify structural syntax")
    void testGenerateIso20022XmlBatch() throws Exception {
        mockMvc.perform(get("/api/v1/treasury/batch/iso20022")
                        .param("schemeCode", "SCHEME-SGNY")
                        .param("districtName", "Pune")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageId").exists())
                .andExpect(jsonPath("$.schemeCode").value("SCHEME-SGNY"))
                .andExpect(jsonPath("$.districtName").value("Pune"))
                .andExpect(jsonPath("$.numberOfTransactions").value(3))
                .andExpect(jsonPath("$.controlSum").value(130000.00))
                .andExpect(jsonPath("$.xmlPayload").exists());

        TreasuryBatchXmlDto batch = treasuryBatchService.generateIso20022Batch("SCHEME-SGNY", "Pune");
        assertThat(batch.getXmlPayload()).contains("<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:pain.001.001.09\"");
        assertThat(batch.getXmlPayload()).contains("<MsgId>" + batch.getMessageId() + "</MsgId>");
        assertThat(batch.getXmlPayload()).contains("<CtrlSum>130000.00</CtrlSum>");
        assertThat(batch.getXmlPayload()).contains("SBIN00004550001");
        assertThat(batch.getXmlPayload()).contains("MahaDBT Direct Benefit Transfer Tranche");
    }

    @Test
    @DisplayName("T2: Process Bank Settlement Return with NACK Rollback and Table 27 DLT Notification")
    void testProcessSettlementReturnWithRollback() throws Exception {
        BankSettlementReturnDto return1 = new BankSettlementReturnDto(
                "BATCH-TEST-001", "INS-101", "GSDTS-2026-PUN-08492", "GSDTS-2026-PUN-08492",
                "Sunita Patil", "****6655", "ERR_NPCI_DE_SEEDED", new BigDecimal("50000.00"),
                "Aadhaar mapping not active on NPCI APBS mapper", "UTR-FAIL-01", Instant.now()
        );
        BankSettlementReturnDto return2 = new BankSettlementReturnDto(
                "BATCH-TEST-001", "INS-102", "GSDTS-2026-NSK-11029", "GSDTS-2026-NSK-11029",
                "Vikas Kadam", "****9901", "ACTC", new BigDecimal("50000.00"),
                "Settlement confirmed by RBI Clearing House", "2026119901124", Instant.now()
        );

        BankSettlementResultDto result = treasuryBatchService.processSettlementReturns("BATCH-TEST-001", List.of(return1, return2));

        assertThat(result.getTotalRecords()).isEqualTo(2);
        assertThat(result.getSettledCount()).isEqualTo(1);
        assertThat(result.getRejectedCount()).isEqualTo(1);
        assertThat(result.isRollbackExecuted()).isTrue();
        assertThat(result.getRejectedVolume()).isEqualByComparingTo(new BigDecimal("50000.00"));
        assertThat(result.getSettledVolume()).isEqualByComparingTo(new BigDecimal("50000.00"));
        assertThat(result.getAuditLedgerBlockHeight()).isGreaterThan(180L);
    }

    @Test
    @DisplayName("T3: Verify all 36 Maharashtra Districts telemetry and geospatial rollup")
    void test36DistrictsGisTelemetry() throws Exception {
        mockMvc.perform(get("/api/v1/gis/districts/telemetry")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(36));

        List<DistrictGisTelemetryDto> districts = districtGisService.getAllDistrictsTelemetry();
        assertThat(districts).hasSize(36);

        // Verify key divisions and districts exist
        assertThat(districts.stream().anyMatch(d -> d.getDistrictCode().equals("PUN"))).isTrue();
        assertThat(districts.stream().anyMatch(d -> d.getDistrictCode().equals("MUM"))).isTrue();
        assertThat(districts.stream().anyMatch(d -> d.getDistrictCode().equals("CSN"))).isTrue();
        assertThat(districts.stream().anyMatch(d -> d.getDistrictCode().equals("NGP"))).isTrue();
        assertThat(districts.stream().anyMatch(d -> d.getDistrictCode().equals("AMR"))).isTrue();
        assertThat(districts.stream().anyMatch(d -> d.getDistrictCode().equals("NSK"))).isTrue();

        // Verify State Summary Rollup
        Map<String, Object> summary = districtGisService.getStateSummary();
        assertThat(summary.get("totalDistricts")).isEqualTo(36);
        assertThat(summary.get("administrativeDivisions")).isEqualTo(6);
        assertThat(summary.get("stateName")).isEqualTo("Maharashtra");
    }

    @Test
    @DisplayName("T4: Verify Statutory CERT-In & NIST SP 800-162 Audit Dossier Clearance (14/14 Controls)")
    void testSecurityAuditDossierEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/security/audit/dossier")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.certificateId").value("CERTIN-MH-2026-DOSSIER-V310"))
                .andExpect(jsonPath("$.totalControlsVerified").value(14))
                .andExpect(jsonPath("$.controlsPassed").value(14))
                .andExpect(jsonPath("$.certificationStatus").value("CERTIFIED_SECURE"))
                .andExpect(jsonPath("$.signoffOfficer").value("Yash Shrimali, Lead System Architect & Sole Full-Stack Developer"))
                .andExpect(jsonPath("$.hmacAuditRootHash").exists());
    }
}
