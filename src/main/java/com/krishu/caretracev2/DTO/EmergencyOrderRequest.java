package com.krishu.caretracev2.DTO;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class EmergencyOrderRequest {
    private List<String> emergencyPersonIds;
}
