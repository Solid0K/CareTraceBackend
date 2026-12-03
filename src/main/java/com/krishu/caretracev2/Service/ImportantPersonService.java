package com.krishu.caretracev2.Service;

import com.krishu.caretracev2.CareRole;
import com.krishu.caretracev2.CustomExceptions.NotFoundException;
import com.krishu.caretracev2.CustomExceptions.NotRelatedException;
import com.krishu.caretracev2.CustomExceptions.UnauthorizedException;
import com.krishu.caretracev2.DTO.EmergencyOrderRequest;
import com.krishu.caretracev2.DTO.ImportantPersonRequest;
import com.krishu.caretracev2.DTO.ImportantPersonResponse;
import com.krishu.caretracev2.DTO.PersonForFlashCard;
import com.krishu.caretracev2.Model.CareTaker;
import com.krishu.caretracev2.Model.ImportantPerson;
import com.krishu.caretracev2.Model.Patient;
import com.krishu.caretracev2.Repository.CareTakerRepo;
import com.krishu.caretracev2.Repository.ImportantPersonRepo;
import com.krishu.caretracev2.Repository.PatientRepo;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ImportantPersonService {

    private final ImportantPersonRepo importantPersonRepo;
    private final CareTakerRepo careTakerRepo;
    private final PatientRepo patientRepo;
    private final PhotoStorageService photoStorageService;

    public ImportantPersonService(ImportantPersonRepo importantPersonRepo, CareTakerRepo careTakerRepo
            , PatientRepo patientRepo,PhotoStorageService photoStorageService) {
        this.importantPersonRepo = importantPersonRepo;
        this.careTakerRepo = careTakerRepo;
        this.patientRepo = patientRepo;
        this.photoStorageService=photoStorageService;
    }

    public ImportantPersonResponse createImportantPerson(ImportantPersonRequest request
            , String patientId, MultipartFile photo, Authentication authentication) throws IOException {
        CareTaker careTaker=careTakerRepo.findByUserId(authentication.getName())
                .orElseThrow(()->new NotFoundException("CareTaker not found"));
        Patient patient=patientRepo.findById(patientId).orElseThrow(()->new NotFoundException("Patient not found"));
        if(!patient.getCareTakerId().equals(careTaker.getId())){
            throw new UnauthorizedException("You are not authorize to access this patient");
        }
        ImportantPerson importantPerson=new ImportantPerson();
        importantPerson.setName(request.getName());
        importantPerson.setRelation(request.getRelation());
        importantPerson.setPhoneNo(request.getPhoneNo());
        importantPerson.setPatientId(patient.getId());
        if(photo!=null && !photo.isEmpty()){
            importantPerson.setPhotoKey(photoStorageService.
                    uploadPhoto(photo, "patients/"+patientId+"/people/"));
        }
        ImportantPerson savedImportantPerson=importantPersonRepo.save(importantPerson);
        return mapToImportantPersonResponse(savedImportantPerson);
    }

    public List<ImportantPersonResponse> getImportantPersons(String patientId,Authentication authentication){
        CareTaker careTaker=getCareTaker(authentication);
        Patient patient=patientRepo.findById(patientId).orElseThrow(()->new NotFoundException("Patient not found"));
        if(!patient.getCareTakerId().equals(careTaker.getId())){
            throw new UnauthorizedException("You are not authorize to access this patient");
        }
        List<ImportantPerson> importantPersons=importantPersonRepo.findByPatientId(patientId);
        return importantPersons.stream().map(this::mapToImportantPersonResponse).toList();
    }

    public ImportantPersonResponse updatePerson(ImportantPersonRequest request
            ,String patientId,String importantPersonId
            ,Authentication authentication,MultipartFile photo) throws IOException {
        CareTaker careTaker=getCareTaker(authentication);
        Patient patient=patientRepo.findById(patientId).orElseThrow(()->new NotFoundException("Patient not found"));
        if(!patient.getCareTakerId().equals(careTaker.getId())){
            throw new UnauthorizedException("You are not authorize to access this patient");
        }
        ImportantPerson importantPerson=importantPersonRepo.findById(importantPersonId)
                .orElseThrow(()->new NotFoundException("Person not found"));
        if(!importantPerson.getPatientId().equals(patientId)){
            throw new NotRelatedException("You are not related to this person");
        }
        boolean wasEmergency=Boolean.TRUE.equals(importantPerson.getIsEmergencyContact());
        importantPerson.setName(request.getName());
        importantPerson.setRelation(request.getRelation());
        importantPerson.setPhoneNo(request.getPhoneNo());
        applyCareFields(importantPerson,request,patientId);
        String oldKey=importantPerson.getPhotoKey();
        if(photo!=null && !photo.isEmpty()){
            importantPerson.setPhotoKey(photoStorageService.
                    uploadPhoto(photo,"patients/"+patientId+"/people/"));
        }
        ImportantPerson savedPerson=importantPersonRepo.save(importantPerson);
        if(photo!=null && !photo.isEmpty()){
            photoStorageService.deletePhoto(oldKey);
        }

        if(wasEmergency && !Boolean.TRUE.equals(savedPerson.getIsEmergencyContact())){
            renumberEmergencyContacts(patientId);
        }
        return mapToImportantPersonResponse(savedPerson);
    }

    public void deletePerson(String importantPersonId,String patientId,Authentication authentication){
        CareTaker careTaker=getCareTaker(authentication);
        Patient patient=patientRepo.findById(patientId).orElseThrow(()->new NotFoundException("Patient not found"));
        if(!patient.getCareTakerId().equals(careTaker.getId())){
            throw new UnauthorizedException("You are not authorize to access this patient");
        }
        ImportantPerson person=importantPersonRepo.findById(importantPersonId).orElseThrow(()
                ->new NotFoundException("Person not found"));
        if(!person.getPatientId().equals(patientId)){
            throw new NotRelatedException("Person and Patient are not related");
        }
        boolean isEmergencyPerson=Boolean.TRUE.equals(person.getIsEmergencyContact());
        importantPersonRepo.delete(person);
        photoStorageService.deletePhoto(person.getPhotoKey());
        if(isEmergencyPerson){
            renumberEmergencyContacts(patientId);
        }
    }

    public List<ImportantPersonResponse> getPatientImportantPerson(Authentication authentication) {
        String patientUserId=authentication.getName();
        Patient patient=patientRepo.findByUserId(patientUserId).orElseThrow(()
                ->new NotFoundException("Patient not found"));
        return importantPersonRepo.findByPatientId(patient.getId()).stream().
                map(this::mapToImportantPersonResponse).toList();
    }

    public List<ImportantPerson> getPersonsPhotos(String patientId){;
        List<ImportantPerson> importantPersons=importantPersonRepo.findByPatientId(patientId);
        return importantPersons.stream().filter(person->person.getPhotoKey()!=null)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public List<ImportantPersonResponse> getEmergencyContactList(
            String patientId, Authentication authentication){
        CareTaker careTaker=getCareTaker(authentication);
        if(!careTaker.getPatientIds().contains(patientId)){
            throw new UnauthorizedException("You dont have permission for this patient");
        }
        return importantPersonRepo.findByPatientId(patientId).stream()
                .filter(p->Boolean.TRUE.equals(p.getIsEmergencyContact()))
                .sorted(Comparator.comparing(ImportantPerson::getEmergencyPriority,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::mapToImportantPersonResponse)
                .toList();
    }

    public List<ImportantPersonResponse> getMyEmergencyContactList(Authentication authentication){
        Patient patient=patientRepo.findByUserId(authentication.getName())
                .orElseThrow(()->new NotFoundException("Patient not found"));
        return importantPersonRepo.findByPatientId(patient.getId()).stream()
                .filter(p->Boolean.TRUE.equals(p.getIsEmergencyContact()))
                .sorted(Comparator.comparing(ImportantPerson::getEmergencyPriority,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::mapToImportantPersonResponse)
                .toList();
    }

    public List<ImportantPersonResponse> reOrderEmergencyPriority(
            String patientId,
            EmergencyOrderRequest request,
            Authentication authentication){
        CareTaker careTaker=getCareTaker(authentication);
        if(!careTaker.getPatientIds().contains(patientId)){
            throw new UnauthorizedException("You dont have permission for this patient");
        }

        List<ImportantPerson> persons=importantPersonRepo.findByPatientId(patientId).stream().
                filter(p->Boolean.TRUE.equals(p.getIsEmergencyContact())).toList();
        List<String> ids=request.getEmergencyPersonIds();
        if(ids==null || new HashSet<>(ids).size()!=ids.size()){
            throw new IllegalArgumentException("Send each emergency contact exactly once");
        }

        Map<String,ImportantPerson> byIds=persons.stream().
                collect(Collectors.toMap(ImportantPerson::getId,p->p));
        for(String id:ids){
            if(!byIds.containsKey(id)){
                throw new NotRelatedException("This person is not an emergency contact of this patient");
            }
        }
        if(ids.size()!=persons.size()){
            throw new IllegalArgumentException("Send every emergency contact, none can be left out");
        }

        for(int i=0;i<ids.size();i++){
            byIds.get(ids.get(i)).setEmergencyPriority(i+1);
        }

        importantPersonRepo.saveAll(byIds.values());
        return getEmergencyContactList(patientId,authentication);
    }

    private ImportantPersonResponse mapToImportantPersonResponse(ImportantPerson importantPerson){
        ImportantPersonResponse response=new ImportantPersonResponse();
        response.setName(importantPerson.getName());
        response.setId(importantPerson.getId());
        response.setPhoneNo(importantPerson.getPhoneNo());
        response.setRelation(importantPerson.getRelation());
        response.setPhotoUrl(photoStorageService.photoUrl(importantPerson.getPhotoKey()));
        response.setRole(importantPerson.getRole()!=null ? importantPerson.getRole() : CareRole.OTHER);
        response.setEmergencyContact(importantPerson.getIsEmergencyContact());
        response.setEmergencyPriority(importantPerson.getEmergencyPriority());
        return response;
    }

    private CareTaker getCareTaker(Authentication authentication){
        return careTakerRepo.findByUserId(authentication.getName()).orElseThrow(()
                ->new NotFoundException("CareTaker not found"));

    }

    private void applyCareFields(ImportantPerson person,ImportantPersonRequest request,String patientId){
        if(request.getRole()==null){
            person.setRole(CareRole.OTHER);
        }else{
            person.setRole(request.getRole());
        }

        if(request.getResponsibility()!=null){
            person.setResponsibility(request.getResponsibility());
        }

        Boolean wants=request.getEmergencyContact();
        if(wants==null){
            wants=person.getIsEmergencyContact();
        }
        if(Boolean.TRUE.equals(wants)){
            if(person.getPhoneNo()==null || person.getPhoneNo().isBlank()){
                throw new IllegalArgumentException("An emergency contact needs a phone number");
            }

            if(!Boolean.TRUE.equals(person.getIsEmergencyContact()) || person.getEmergencyPriority()==null){
                person.setEmergencyPriority(nextEmergencyPriority(patientId));
            }
            person.setIsEmergencyContact(true);
        }else{
            person.setIsEmergencyContact(false);
            person.setEmergencyPriority(null);
        }
    }

    private int nextEmergencyPriority(String patientId){
        return importantPersonRepo.findByPatientId(patientId).stream()
                .filter(p->Boolean.TRUE.equals(p.getIsEmergencyContact()) && p.getEmergencyPriority()!=null)
                .mapToInt(ImportantPerson::getEmergencyPriority)
                .max().orElse(0)+1;
    }

    private void renumberEmergencyContacts(String patientId){
        List<ImportantPerson> contacts=importantPersonRepo.findByPatientId(patientId).stream()
                .filter(p->Boolean.TRUE.equals(p.getIsEmergencyContact()))
                .sorted(Comparator.comparing(ImportantPerson::getEmergencyPriority,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        for(int i=0;i<contacts.size();i++){
            contacts.get(i).setEmergencyPriority(i+1);
        }
        importantPersonRepo.saveAll(contacts);
    }
}