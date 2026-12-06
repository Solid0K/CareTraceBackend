package com.krishu.caretracev2.DTO;

import com.krishu.caretracev2.CareNoteType;
import com.krishu.caretracev2.ObservationCategory;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class CareNoteResponse {
    private String id;
    private CareNoteType type;
    private String title;
    private String content;
    private LocalDateTime occurredAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String relatedPersonId;
    private String relationPersonName;
    private boolean sharedWithPatient;
    private ObservationCategory category;
    private Integer rating;
    private Integer durationMinutes;
}
