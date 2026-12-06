package com.krishu.caretracev2.Model;

import com.krishu.caretracev2.CareNoteType;
import com.krishu.caretracev2.ObservationCategory;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Getter
@Setter
@Document(collection="care_note")
public class CareNote {
    @Id
    private String id;
    private String patientId;
    private CareNoteType type;
    private String title;
    private String content;
    private LocalDateTime occurredAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String relatedPersonId;
    private String relatedPersonName;
    private String authorUserId;
    private Boolean sharedWithPatient=false;
    private ObservationCategory category;
    private Integer rating;
    private Integer durationMinutes;
}
