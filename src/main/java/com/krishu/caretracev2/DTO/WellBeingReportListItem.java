package com.krishu.caretracev2.DTO;

import com.krishu.caretracev2.ReportSource;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Setter
@Getter
public class WellBeingReportListItem {
    private String id;
    private LocalDate periodFrom;
    private LocalDate periodTo;
    private LocalDateTime generatedAt;
    private ReportSource source;
    private int insightCount;
    private Double medicationAdherenceRate;
    private Double routineCompletionRate;
}
