package com.krishu.caretracev2.DTO;

import com.krishu.caretracev2.CareRole;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class ImportantPersonRequest {
    private String name;
    private String relation;
    private String phoneNo;
    private CareRole role;
    private  String responsibility;
    private Boolean emergencyContact;
}
