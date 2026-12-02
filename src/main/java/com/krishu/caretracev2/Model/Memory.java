package com.krishu.caretracev2.Model;

import com.krishu.caretracev2.DatePrecision;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

@Getter
@Setter
@Document(collection = "Memory")
public class Memory extends KnownWorldRecord {

    @Id
    private String id;

    private String title;
    private String contextNote;
    private String photoKey;

    private LocalDate eventDate;
    private DatePrecision datePrecision;
}