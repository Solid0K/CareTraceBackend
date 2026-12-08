package com.krishu.caretracev2.DTO;

import com.krishu.caretracev2.ActivityType;
import com.krishu.caretracev2.ObservationCategory;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Getter
@Setter
public class WellBeingSummaryResponse {
    private String patientId;
    private LocalDateTime from;
    private LocalDateTime to;
    private LocalDateTime generatedAt;
    private RoutineSummary routineSummary;
    private MedicationSummary medicationSummary;
    private AlertSummary alertSummary;
    private ObservationSummary observationSummary;

    @Getter
    @Setter
    public static class RoutineSummary{
        private long total;
        private long completed;
        private long missed;
        private long pending;
        private long confirmedByCareTaker;
        private Double completionRate;
        private Map<ActivityType,TypeStats> byActivityType=new EnumMap<>(ActivityType.class);
    }

    @Getter
    @Setter
    public static class TypeStats{
        private long completed;
        private long missed;
    }

    @Getter
    @Setter
    public static class MedicationSummary{
        private long totalDoses;
        private long taken;
        private long missed;
        private long pending;
        private long takenLate;
        private Double adherenceRate;
        private List<MedicationStats> medicationStats=new ArrayList<>();
    }

    @Getter
    @Setter
    public static class MedicationStats{
        private String medicationId;
        private String name;
        private long taken;
        private long missed;
        private Double adherenceRate;
    }

    @Getter
    @Setter
    public static class AlertSummary{
        private long total;
        private long sos;
        private long geofenceBreach;
        private long stillActive;
    }

    @Getter
    @Setter
    public static class ObservationSummary{
        private long total;
        Map<ObservationCategory,CategoryStats> byCategory=new EnumMap<>(ObservationCategory.class);
    }

    @Getter
    @Setter
    public static class CategoryStats{
        private long count;
        private Double averageRating;
        private Double averageDurationMinutes;
        private long ratingCount;
        private long durationCount;
    }
}
