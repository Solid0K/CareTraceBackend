package com.krishu.caretracev2.Service;

import com.krishu.caretracev2.CareNoteType;
import com.krishu.caretracev2.CustomExceptions.NotFoundException;
import com.krishu.caretracev2.CustomExceptions.NotRelatedException;
import com.krishu.caretracev2.CustomExceptions.UnauthorizedException;
import com.krishu.caretracev2.DTO.CareNoteRequest;
import com.krishu.caretracev2.DTO.CareNoteResponse;
import com.krishu.caretracev2.DTO.PatientCareNoteResponse;
import com.krishu.caretracev2.Model.CareNote;
import com.krishu.caretracev2.Model.CareTaker;
import com.krishu.caretracev2.Model.ImportantPerson;
import com.krishu.caretracev2.Model.Patient;
import com.krishu.caretracev2.ObservationCategory;
import com.krishu.caretracev2.Repository.CareNoteRepo;
import com.krishu.caretracev2.Repository.CareTakerRepo;
import com.krishu.caretracev2.Repository.ImportantPersonRepo;
import com.krishu.caretracev2.Repository.PatientRepo;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CareNoteService {

    private final PatientRepo patientRepo;
    private final CareTakerRepo careTakerRepo;
    private final CareNoteRepo careNoteRepo;
    private final ImportantPersonRepo importantPersonRepo;

    private static final int MAX_CONTENT_LENGTH=2000;
    private static final int MAX_RESULTS=200;

    public CareNoteService(PatientRepo patientRepo,
                           CareTakerRepo careTakerRepo,
                           CareNoteRepo careNoteRepo,
                           ImportantPersonRepo importantPersonRepo) {
        this.patientRepo = patientRepo;
        this.careTakerRepo = careTakerRepo;
        this.careNoteRepo = careNoteRepo;
        this.importantPersonRepo=importantPersonRepo;
    }

    public CareNoteResponse addNote(String patientId, CareNoteRequest request, Authentication authentication){
        careTakerAuthentication(patientId,authentication);
        validate(request);
        CareNote note=new CareNote();
        note.setPatientId(patientId);
        note.setAuthorUserId(authentication.getName());
        note.setCreatedAt(LocalDateTime.now());
        applyRequest(note,request,patientId);
        return mapToResponse(careNoteRepo.save(note));
    }

    public CareNoteResponse updateNote(String patientId,
                                       String noteId,
                                       CareNoteRequest request,
                                       Authentication authentication){
        careTakerAuthentication(patientId,authentication);
        validate(request);
        CareNote note=noteOfPatient(patientId,noteId);
        applyRequest(note,request,patientId);
        note.setUpdatedAt(LocalDateTime.now());
        return mapToResponse(note);
    }

    public void deleteNote(String patientId,String noteId,Authentication authentication){
        careTakerAuthentication(patientId,authentication);
        careNoteRepo.delete(noteOfPatient(patientId,noteId));
    }

    public List<CareNoteResponse> getNotes(String patientId, CareNoteType type, String personId,
                                           LocalDateTime from, LocalDateTime to, Authentication authentication){
        careTakerAuthentication(patientId,authentication);
        LocalDateTime end=(to!=null)?to:LocalDateTime.now();
        LocalDateTime start=(from!=null)?from:end.minusDays(30);
        return careNoteRepo.findByPatientIdAndOccurredAtBetweenOrderByOccurredAtDesc(patientId,start,end).stream()
                .filter(n->type==null || n.getType()==type)
                .filter(n->personId==null || personId.equals(n.getRelatedPersonId()))
                .limit(MAX_RESULTS)
                .map(this::mapToResponse)
                .toList();
    }

    public List<PatientCareNoteResponse> getMySharedNotes(Authentication authentication){
        Patient patient=patientRepo.findByUserId(authentication.getName())
                .orElseThrow(()->new NotFoundException("Patient not found"));
        return careNoteRepo.findTop50ByPatientIdAndSharedWithPatientTrueOrderByOccurredAtDesc(patient.getId())
                .stream()
                .filter(n->n.getType()!=CareNoteType.OBSERVATION)   // second lock, in case data was edited directly
                .map(this::mapToPatientResponse)
                .toList();
    }

    private void validate(CareNoteRequest request){
        if(request.getContent()==null || request.getContent().isBlank()){
            throw new IllegalArgumentException("Content is required");
        }
        if(Boolean.TRUE.equals(request.getShareWithPatient())
                && (request.getType()==null || request.getType()==CareNoteType.OBSERVATION)){
            throw new IllegalArgumentException("Only updates and contact records can be shared with the patient");
        }
        if(request.getContent().length()>MAX_CONTENT_LENGTH){
            throw new IllegalArgumentException("Content must be at most "+MAX_CONTENT_LENGTH+" characters");
        }
        if(request.getType()== CareNoteType.CONTACT
                && (request.getRelatedPersonId()==null || request.getRelatedPersonId().isBlank())){
            throw new IllegalArgumentException("A contact record needs the person who was contacted");
        }
        if(request.getOccurredAt()!=null && request.getOccurredAt().isAfter(LocalDateTime.now().plusMinutes(5))){
            throw new IllegalArgumentException("The time cannot be in the future");
        }
        boolean isObservation=request.getType()==null || request.getType()==CareNoteType.OBSERVATION;
        if(!isObservation && (request.getCategory()!=null || request.getRating()!=null
                || request.getDurationMinutes()!=null)){
            throw new IllegalArgumentException("Category, rating and duration can only be set on observations");
        }
        if(request.getRating()!=null && (request.getRating()<1 || request.getRating()>5)){
            throw new IllegalArgumentException("Rating must be between 1 and 5");
        }
        if(request.getDurationMinutes()!=null){
            if(request.getDurationMinutes()<0 || request.getDurationMinutes()>1440){
                throw new IllegalArgumentException("Duration must be between 0 and 1440 minutes");
            }
            if(request.getCategory()!= ObservationCategory.SLEEP
                    && request.getCategory()!=ObservationCategory.PHYSICAL_ACTIVITY){
                throw new IllegalArgumentException("Duration only applies to sleep and physical activity");
            }
        }
    }

    private void applyRequest(CareNote note, CareNoteRequest request, String patientId){
        note.setType(request.getType()!=null ? request.getType() : CareNoteType.OBSERVATION);
        if(note.getType()==CareNoteType.OBSERVATION){
            note.setCategory(request.getCategory()!=null ? request.getCategory() : ObservationCategory.OTHER);
            note.setRating(request.getRating());
            note.setDurationMinutes(request.getDurationMinutes());
        }else{
            note.setCategory(null);
            note.setRating(null);
            note.setDurationMinutes(null);
        }
        note.setTitle(request.getTitle());
        note.setContent(request.getContent().trim());
        if(request.getOccurredAt()!=null){
            note.setOccurredAt(request.getOccurredAt());
        }else{
            note.setOccurredAt(LocalDateTime.now());
        }
        if(request.getRelatedPersonId()!=null && !request.getRelatedPersonId().isBlank()){
            ImportantPerson person=importantPersonRepo.findById(request.getRelatedPersonId())
                    .orElseThrow(()->new NotFoundException("Person not found"));
            if(!patientId.equals(person.getPatientId())){
                throw new NotRelatedException("This person is not in this patient's care circle");
            }
            note.setRelatedPersonId(person.getId());
            note.setRelatedPersonName(person.getName());
        }else{
            note.setRelatedPersonId(null);
            note.setRelatedPersonName(null);
        }
        if(request.getShareWithPatient()!=null){
            note.setSharedWithPatient(request.getShareWithPatient());
        }
        if(note.getType()==CareNoteType.OBSERVATION){
            note.setSharedWithPatient(false);
        }
    }

    private void careTakerAuthentication(String patientId,Authentication authentication){
        CareTaker careTaker=careTakerRepo.findByUserId(authentication.getName()).
                orElseThrow(()->new NotFoundException("CareTaker not found"));
        if(!careTaker.getPatientIds().contains(patientId)){
            throw new UnauthorizedException("You are not authorized for this patient");
        }
    }

    private CareNote noteOfPatient(String patientId,String noteId){
        CareNote note=careNoteRepo.findById(noteId).orElseThrow(()->new NotFoundException("Note not found"));
        if(!note.getPatientId().equals(patientId)){
            throw new NotRelatedException("This note is not related to this patient");
        }
        return note;
    }

    private CareNoteResponse mapToResponse(CareNote note){
        CareNoteResponse response=new CareNoteResponse();
        response.setId(note.getId());
        response.setType(note.getType());
        response.setTitle(note.getTitle());
        response.setContent(note.getContent());
        response.setOccurredAt(note.getOccurredAt());
        response.setCreatedAt(note.getCreatedAt());
        response.setUpdatedAt(note.getUpdatedAt());
        response.setRelatedPersonId(note.getRelatedPersonId());
        response.setRelationPersonName(note.getRelatedPersonName());
        response.setSharedWithPatient(note.getSharedWithPatient());

        if(note.getType()==CareNoteType.OBSERVATION){
            response.setCategory(note.getCategory()!=null ? note.getCategory() : ObservationCategory.OTHER);
            response.setRating(note.getRating());
            response.setDurationMinutes(note.getDurationMinutes());
        }
        return response;
    }

    private PatientCareNoteResponse mapToPatientResponse(CareNote note){
        PatientCareNoteResponse response=new PatientCareNoteResponse();
        response.setId(note.getId());
        response.setTitle(note.getTitle());
        response.setContent(note.getContent());
        response.setOccurredAt(note.getOccurredAt());
        response.setRelatedPersonName(note.getRelatedPersonName());
        return response;
    }
}
