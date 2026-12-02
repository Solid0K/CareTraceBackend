package com.krishu.caretracev2.Model;

import com.krishu.caretracev2.ClientRole;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.Instant;

@Getter
@Setter
public abstract class KnownWorldRecord {

    @Indexed
    private String patientId;

    private Instant createdAt;
    private Instant updatedAt;

    private String createdBy;
    private String updatedBy;
    private ClientRole createdByRole;

    private String sourceNote;

    private boolean archived = false;
}