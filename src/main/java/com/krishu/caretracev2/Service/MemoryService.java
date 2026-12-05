package com.krishu.caretracev2.Service;

import com.krishu.caretracev2.ClientRole;
import com.krishu.caretracev2.CustomExceptions.InvalidRequestException;
import com.krishu.caretracev2.CustomExceptions.NotFoundException;
import com.krishu.caretracev2.DTO.MemoryRequest;
import com.krishu.caretracev2.DTO.MemoryResponse;
import com.krishu.caretracev2.Model.Memory;
import com.krishu.caretracev2.Model.Patient;
import com.krishu.caretracev2.Repository.MemoryRepo;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import com.krishu.caretracev2.CustomExceptions.UnauthorizedException;

@Service
public class MemoryService {

    private final MemoryRepo memoryRepo;
    private final PatientAccessService patientAccessService;
    private final PhotoStorageService photoStorageService;

    public MemoryService(MemoryRepo memoryRepo,
            PatientAccessService patientAccessService,
            PhotoStorageService photoStorageService) {
        this.memoryRepo = memoryRepo;
        this.patientAccessService = patientAccessService;
        this.photoStorageService = photoStorageService;
    }

    // A date and its precision must be both present or both missing.
    private void validateDate(MemoryRequest request) {
        if (request.getEventDate() != null && request.getDatePrecision() == null) {
            throw new InvalidRequestException("Event date needs a date precision");
        }
        if (request.getEventDate() == null && request.getDatePrecision() != null) {
            throw new InvalidRequestException("Date precision needs an event date");
        }
    }

    // Converts the stored Memory into the shape the client receives.
    private MemoryResponse mapToResponse(Memory memory) {
        MemoryResponse response = new MemoryResponse();
        response.setId(memory.getId());
        response.setPatientId(memory.getPatientId());
        response.setTitle(memory.getTitle());
        response.setContextNote(memory.getContextNote());
        response.setPhotoUrl(photoStorageService.photoUrl(memory.getPhotoKey()));
        response.setSourceNote(memory.getSourceNote());
        response.setEventDate(memory.getEventDate());
        response.setDatePrecision(memory.getDatePrecision());
        response.setCreatedAt(memory.getCreatedAt());
        response.setUpdatedAt(memory.getUpdatedAt());
        response.setCreatedByRole(memory.getCreatedByRole());
        return response;
    }

    public MemoryResponse addMemory(String patientId, MemoryRequest request, MultipartFile photoFile,
            Authentication authentication) {
        Patient patient = patientAccessService.getOwnedPatient(patientId, authentication);
        return createMemory(patient, request, photoFile, authentication, ClientRole.CARETAKER);

    }

    public MemoryResponse addMyMemory(MemoryRequest request, MultipartFile photoFile, Authentication authentication) {
        Patient patient = patientAccessService.getPatientForUser(authentication);
        return createMemory(patient, request, photoFile, authentication, ClientRole.PATIENT);

    }

    private MemoryResponse createMemory(Patient patient, MemoryRequest request,
            MultipartFile photoFile, Authentication authentication,
            ClientRole role) {
        validateDate(request);
        Memory memory = new Memory();
        memory.setPatientId(patient.getId());
        memory.setTitle(request.getTitle());
        
        memory.setContextNote(request.getContextNote());
        memory.setSourceNote(request.getSourceNote());      // add this line
        
        memory.setEventDate(request.getEventDate());
        memory.setDatePrecision(request.getDatePrecision());
        Instant now = Instant.now();
        memory.setCreatedAt(now);
        memory.setUpdatedAt(now);
        memory.setCreatedBy(authentication.getName());
        memory.setUpdatedBy(authentication.getName());
        memory.setCreatedByRole(role);
        if (photoFile != null && !photoFile.isEmpty()) {
            String key = photoStorageService.uploadPhoto(photoFile, "patients/" + patient.getId() + "/memories/");
            memory.setPhotoKey(key);
        }
        Memory saved;
        try {
            saved = memoryRepo.save(memory);
        } catch (RuntimeException e) {
            photoStorageService.deletePhoto(memory.getPhotoKey());
            throw e;
        }
        
        return mapToResponse(saved);
    }
    private List<MemoryResponse> listMemories(Patient patient) {

    List<Memory> memories = memoryRepo.findByPatientIdAndArchivedNotOrderByCreatedAtDesc(patient.getId(), true);

    List<MemoryResponse> responses = new ArrayList<>();

    for (Memory memory : memories) {
        responses.add(mapToResponse(memory));
    }

    return responses;
}
public List<MemoryResponse> getMyMemories(Authentication authentication){
    Patient patient=patientAccessService.getPatientForUser(authentication);
    return listMemories(patient);
}
public List<MemoryResponse> getMemories(String patientId, Authentication authentication){
    Patient patient=patientAccessService.getOwnedPatient(patientId,authentication);
return listMemories(patient);}
private Memory findMemory(Patient patient,String memoryId){
    Memory memory= memoryRepo.findByIdAndPatientId(memoryId,patient.getId())
            .orElseThrow(()->new NotFoundException("Memory not found"));
            if(memory.isArchived()){
                throw new NotFoundException("Memory not found");
            }
            return memory;
}
public MemoryResponse getMemory(String patientId,String memoryId,Authentication authentication){
    Patient patient=patientAccessService.getOwnedPatient(patientId,authentication);
    return mapToResponse(findMemory(patient,memoryId));
}
public MemoryResponse getMyMemory(String memoryId,Authentication authentication){
    Patient patient=patientAccessService.getPatientForUser(authentication);
    return mapToResponse(findMemory(patient,memoryId));
}
public void archiveMemory(String patientId, String memoryId, Authentication authentication) {
    Patient patient = patientAccessService.getOwnedPatient(patientId, authentication);
    Memory memory = findMemory(patient, memoryId);
    memory.setArchived(true);
    memory.setUpdatedAt(Instant.now());
    memory.setUpdatedBy(authentication.getName());
    memoryRepo.save(memory);
}
private MemoryResponse applyUpdate(Memory memory, MemoryRequest request,
                                   MultipartFile photoFile, Authentication authentication) {

    // Step 1: stop bad dates before anything expensive happens
    validateDate(request);

    // Step 2: overwrite the five content fields from the request
    memory.setTitle(request.getTitle());
    memory.setContextNote(request.getContextNote());
    memory.setSourceNote(request.getSourceNote());
    memory.setEventDate(request.getEventDate());
    memory.setDatePrecision(request.getDatePrecision());

    // ... contextNote, sourceNote, eventDate, datePrecision

    // Step 3: record who changed it and when
    memory.setUpdatedAt(Instant.now());
    memory.setUpdatedBy(authentication.getName());

    // Step 4: if a new photo was sent, upload it and remember the old key
    String oldKey = memory.getPhotoKey();
    String newKey = null;
    if (photoFile != null && !photoFile.isEmpty()) {
        newKey = photoStorageService.uploadPhoto(photoFile,
                "patients/" + memory.getPatientId() + "/memories/");
        memory.setPhotoKey(newKey);
    }

    // Step 5: save; if it fails, delete the NEW photo and rethrow
    Memory saved;
    try {
        saved = memoryRepo.save(memory);
    } catch (RuntimeException e) {
        photoStorageService.deletePhoto(newKey);
        throw e;
    }

    // Step 6: only after a successful save, delete the OLD photo
    if (newKey != null) {
        photoStorageService.deletePhoto(oldKey);
    }

    return mapToResponse(saved);
}
public MemoryResponse updateMemory(String patientId, String memoryId, MemoryRequest request,
                                   MultipartFile photoFile, Authentication authentication) {
    Patient patient = patientAccessService.getOwnedPatient(patientId, authentication);
    Memory memory = findMemory(patient, memoryId);
    return applyUpdate(memory, request, photoFile, authentication);
}
public MemoryResponse updateMyMemory(String memoryId,MemoryRequest request,MultipartFile photoFile,Authentication authentication){
    Patient patient=patientAccessService.getPatientForUser(authentication);
    Memory memory =findMemory(patient,memoryId);
    if(!authentication.getName().equals(memory.getCreatedBy())){
        throw new UnauthorizedException("You can only edit memories you created ");
    }
    return applyUpdate(memory,request,photoFile,authentication);

}   
}





