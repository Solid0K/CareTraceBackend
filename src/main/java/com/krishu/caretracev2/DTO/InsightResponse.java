package com.krishu.caretracev2.DTO;

import com.krishu.caretracev2.InsightMetric;
import com.krishu.caretracev2.InsightTrend;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InsightResponse {
    private InsightMetric insight;
    private String subject;// medication name or observation category, when relevant
    private InsightTrend trend;
    private Double currentValue;
    private Double previousValue;
    private Double change;
    private String message;// readable sentence
    private String basedOn;// what the numbers come from
}
