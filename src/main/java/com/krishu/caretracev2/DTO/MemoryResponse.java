package com.krishu.caretracev2.DTO;

import com.krishu.caretracev2.ClientRole;
import com.krishu.caretracev2.DatePrecision;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
public class MemoryResponse {

    private String id;
    private String patientId;

    private String title;
    private String contextNote;
    private String photoUrl;

    private String sourceNote;

    private LocalDate eventDate;
    private DatePrecision datePrecision;

    private Instant createdAt;
    private Instant updatedAt;
    private ClientRole createdByRole;
}