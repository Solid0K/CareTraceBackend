package com.krishu.caretracev2.Model;

import com.krishu.caretracev2.CareRole;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@NoArgsConstructor
@Document(collection="ImportantPerson")
public class ImportantPerson {
    @Id
    private String id;
    private String name;
    private String relation;
    private String phoneNo;
    private String photoKey;
    private String patientId;
    private CareRole role;
    private String responsibility;
    private Boolean isEmergencyContact=false;
    private Integer emergencyPriority;
}
