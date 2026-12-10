package com.krishu.caretracev2.DTO;

import com.krishu.caretracev2.ReportSource;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class WellBeingReportResponse {
    private String id;
    private String patientId;
    private LocalDate periodFrom;
    private LocalDate periodTo;
    private LocalDate previousFrom;
    private LocalDate previousTo;
    private LocalDateTime generatedAt;
    private ReportSource source;
    private WellBeingSummaryResponse summary;
    private List<InsightResponse> insights=new ArrayList<>();
    private String comparisonNote;
}
