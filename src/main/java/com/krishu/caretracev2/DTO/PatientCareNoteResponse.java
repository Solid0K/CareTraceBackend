package com.krishu.caretracev2.DTO;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class PatientCareNoteResponse {
    private String id;
    private String title;
    private String content;
    private LocalDateTime occurredAt;
    private String relatedPersonName;
}
