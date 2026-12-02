package com.krishu.caretracev2.DTO;

import com.krishu.caretracev2.DatePrecision;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class MemoryRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 100, message = "Title must be at most 100 characters")
    private String title;

    @Size(max = 2000, message = "Context note must be at most 2000 characters")
    private String contextNote;

    @Size(max = 300, message = "Source note must be at most 300 characters")
    private String sourceNote;

    private LocalDate eventDate;

    private DatePrecision datePrecision;
}