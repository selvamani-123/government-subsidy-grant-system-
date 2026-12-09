package com.subsidy.platform.treasury;

import com.subsidy.platform.treasury.dto.BankSettlementResultDto;
import com.subsidy.platform.treasury.dto.BankSettlementReturnDto;
import com.subsidy.platform.treasury.dto.TreasuryBatchXmlDto;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Sovereign Treasury ISO 20022 Banking Interchange & Clearing Controller.
 * Exposes PFMS 2.0 pain.001.001.09 XML batch generation, clearing return ingestion,
 * and automated zero-overdraft ledger rollback endpoints.
 */
@RestController
@RequestMapping("/api/v1/treasury/batch")
public class TreasuryBatchController {

    private final TreasuryBatchService treasuryBatchService;

    public TreasuryBatchController(TreasuryBatchService treasuryBatchService) {
        this.treasuryBatchService = treasuryBatchService;
    }

    @GetMapping("/iso20022")
    public ResponseEntity<TreasuryBatchXmlDto> generateIso20022Batch(
            @RequestParam(required = false, defaultValue = "SCHEME-SGNY") String schemeCode,
            @RequestParam(required = false, defaultValue = "Pune") String districtName) {
        TreasuryBatchXmlDto dto = treasuryBatchService.generateIso20022Batch(schemeCode, districtName);
        return ResponseEntity.ok(dto);
    }

    @GetMapping(value = "/iso20022/download", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> downloadIso20022Xml(
            @RequestParam(required = false, defaultValue = "SCHEME-SGNY") String schemeCode,
            @RequestParam(required = false, defaultValue = "Pune") String districtName) {
        TreasuryBatchXmlDto dto = treasuryBatchService.generateIso20022Batch(schemeCode, districtName);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + dto.getMessageId() + ".xml\"")
                .contentType(MediaType.APPLICATION_XML)
                .body(dto.getXmlPayload());
    }

    @PostMapping("/process-return")
    public ResponseEntity<BankSettlementResultDto> processSettlementReturn(
            @RequestParam(required = false) String batchMessageId,
            @RequestBody(required = false) List<BankSettlementReturnDto> returns) {
        BankSettlementResultDto result = treasuryBatchService.processSettlementReturns(batchMessageId, returns);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/sample-returns")
    public ResponseEntity<List<BankSettlementReturnDto>> getSampleReturns(
            @RequestParam(required = false, defaultValue = "PFMS-MH-20261115-094101") String batchMessageId) {
        List<BankSettlementReturnDto> sample = treasuryBatchService.generateSampleReturns(batchMessageId);
        return ResponseEntity.ok(sample);
    }

    @GetMapping("/history")
    public ResponseEntity<List<TreasuryBatchXmlDto>> getBatchHistory() {
        return ResponseEntity.ok(treasuryBatchService.getBatchHistory());
    }

    @GetMapping("/returns/history")
    public ResponseEntity<List<BankSettlementResultDto>> getReturnHistory() {
        return ResponseEntity.ok(treasuryBatchService.getReturnHistory());
    }
}
