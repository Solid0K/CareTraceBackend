package com.krishu.caretracev2.DTO;

import com.krishu.caretracev2.CareRole;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class ImportantPersonResponse {
    private String id;
    private String name;
    private String relation;
    private String phoneNo;
    private String photoUrl;
    private CareRole role;
    private  String responsibility;
    private Boolean emergencyContact;
    private Integer emergencyPriority;
}
