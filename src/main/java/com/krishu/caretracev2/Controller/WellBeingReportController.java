package com.krishu.caretracev2.Controller;

import com.krishu.caretracev2.DTO.WellBeingReportListItem;
import com.krishu.caretracev2.DTO.WellBeingReportResponse;
import com.krishu.caretracev2.ReportSource;
import com.krishu.caretracev2.Service.WellBeingReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/wellbeingreport")
public class WellBeingReportController {
    private final WellBeingReportService reportService;

    public WellBeingReportController(WellBeingReportService reportService){
        this.reportService=reportService;
    }

    @PostMapping("/reports/{patientId}")                 // ?from=&to= (default: the last 7 days)
    public ResponseEntity<WellBeingReportResponse> createReport(
            @PathVariable String patientId,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
            Authentication authentication){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reportService.createManualReport(patientId,from,to,authentication));
    }

    @GetMapping("/reports/{patientId}")                  // ?source=AUTOMATIC&from=&to= (default: last 180 days)
    public ResponseEntity<List<WellBeingReportListItem>> getReports(
            @PathVariable String patientId,
            @RequestParam(required=false) ReportSource source,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
            Authentication authentication){
        return ResponseEntity.ok(reportService.getReports(patientId,from,to,source,authentication));
    }

    @GetMapping("/reports/{patientId}/{reportId}")
    public ResponseEntity<WellBeingReportResponse> getReport(
            @PathVariable String patientId,
            @PathVariable String reportId,
            Authentication authentication){
        return ResponseEntity.ok(reportService.getReport(patientId,reportId,authentication));
    }
}
