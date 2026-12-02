package com.krishu.caretracev2.Service;

import com.krishu.caretracev2.CustomExceptions.NotFoundException;
import com.krishu.caretracev2.CustomExceptions.UnauthorizedException;
import com.krishu.caretracev2.Model.CareTaker;
import com.krishu.caretracev2.Model.Patient;
import com.krishu.caretracev2.Repository.CareTakerRepo;
import com.krishu.caretracev2.Repository.PatientRepo;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class PatientAccessService {

    private final CareTakerRepo careTakerRepo;
    private final PatientRepo patientRepo;

    public PatientAccessService(CareTakerRepo careTakerRepo, PatientRepo patientRepo) {
        this.careTakerRepo = careTakerRepo;
        this.patientRepo = patientRepo;
    }

    // Caretaker path: returns the patient only if this caretaker owns them.
    public Patient getOwnedPatient(String patientId, Authentication authentication) {
        CareTaker careTaker = careTakerRepo.findByUserId(authentication.getName())
                .orElseThrow(() -> new NotFoundException("CareTaker not found"));

        Patient patient = patientRepo.findById(patientId)
                .orElseThrow(() -> new NotFoundException("Patient not found"));

        if (!careTaker.getId().equals(patient.getCareTakerId())) {
            throw new UnauthorizedException("You are not allowed to access this patient");
        }
        return patient;
    }

    // Patient path: the patient comes from the logged-in user, never from the request.
    public Patient getPatientForUser(Authentication authentication) {
        return patientRepo.findByUserId(authentication.getName())
                .orElseThrow(() -> new NotFoundException("Patient not found"));
    }
    
}