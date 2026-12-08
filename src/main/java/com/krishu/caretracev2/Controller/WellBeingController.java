package com.krishu.caretracev2.Controller;

import com.krishu.caretracev2.DTO.WellBeingComparisonResponse;
import com.krishu.caretracev2.DTO.WellBeingSummaryResponse;
import com.krishu.caretracev2.Service.WellBeingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/wellbeing")
public class WellBeingController {

    private final WellBeingService wellBeingService;

    public WellBeingController(WellBeingService wellBeingService){
        this.wellBeingService=wellBeingService;
    }

    @GetMapping("/generateReport/{patientId}")
    public ResponseEntity<WellBeingSummaryResponse> generatePatientSummary(
            @PathVariable String patientId,
            @RequestParam(required=false) @DateTimeFormat(iso= DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
            Authentication authentication){
        return ResponseEntity.ok(wellBeingService.getPatientSummary(patientId,from,to,authentication));
    }

    @GetMapping("/compare/{patientId}")
    public WellBeingComparisonResponse compareWellBeing(
            @PathVariable String patientId,
            @RequestParam(required=false) @DateTimeFormat(iso= DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso= DateTimeFormat.ISO.DATE) LocalDate to,
            Authentication authentication){
        return wellBeingService.getComparison(patientId,from,to,authentication);
    }
}
