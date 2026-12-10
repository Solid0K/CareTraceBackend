package com.krishu.caretracev2.Model;

import com.krishu.caretracev2.DTO.InsightResponse;
import com.krishu.caretracev2.DTO.WellBeingSummaryResponse;
import com.krishu.caretracev2.ReportSource;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Document(collection="wellbeing_report")
public class WellBeingReport {
    @Id
    private String id;
    private String patientId;
    private LocalDate periodFrom;
    private LocalDate periodTo;
    private LocalDate previousFrom;
    private LocalDate previousTo;
    private LocalDateTime generatedAt;
    private ReportSource source;
    private String generatedByUserId;            // null for automatic reports
    private WellBeingSummaryResponse summary;
    private List<InsightResponse> insights=new ArrayList<>();
    private String comparisonNote;
}
