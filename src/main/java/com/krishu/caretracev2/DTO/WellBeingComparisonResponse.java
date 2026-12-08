package com.krishu.caretracev2.DTO;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class WellBeingComparisonResponse {
    private String patientId;
    private LocalDate currentFrom,currentTo,previousFrom,previousTo;
    private LocalDateTime generatedAt;
    private List<InsightResponse> insightResponses=new ArrayList<>();
    private String note;
    private WellBeingSummaryResponse current;
    private WellBeingSummaryResponse previous;
}
