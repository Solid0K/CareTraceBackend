package com.krishu.caretracev2.DTO;

import com.krishu.caretracev2.CareNoteType;
import com.krishu.caretracev2.ObservationCategory;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class CareNoteRequest {
    private CareNoteType type;
    private String title;
    private String content;
    private LocalDateTime occurredAt;
    private String relatedPersonId;
    private Boolean shareWithPatient;
    private ObservationCategory category;
    private Integer rating;
    private Integer durationMinutes;
}
