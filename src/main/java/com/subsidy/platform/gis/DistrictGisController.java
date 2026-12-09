package com.subsidy.platform.gis;

import com.subsidy.platform.gis.dto.DistrictGisTelemetryDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Sovereign 36-District GIS Geointelligence Controller for Maharashtra.
 * Exposes live district telemetry, budgetary utilization, and agrarian distress indicators
 * for executive dashboards and citizen RTI Section 4(1)(b) transparency disclosures.
 * 
 * Lead Author: Yash Shrimali (Group 2 Lead System Architect & Sole Developer)
 */
@RestController
@RequestMapping("/api/v1/gis/districts")
public class DistrictGisController {

    private final DistrictGisService districtGisService;

    public DistrictGisController(DistrictGisService districtGisService) {
        this.districtGisService = districtGisService;
    }

    @GetMapping("/telemetry")
    public ResponseEntity<List<DistrictGisTelemetryDto>> getAllDistrictsTelemetry() {
        return ResponseEntity.ok(districtGisService.getAllDistrictsTelemetry());
    }

    @GetMapping("/{districtCode}")
    public ResponseEntity<DistrictGisTelemetryDto> getDistrictTelemetry(@PathVariable String districtCode) {
        return districtGisService.getDistrictTelemetry(districtCode)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getStateSummary() {
        return ResponseEntity.ok(districtGisService.getStateSummary());
    }
}

