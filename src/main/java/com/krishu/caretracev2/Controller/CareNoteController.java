package com.krishu.caretracev2.Controller;

import com.krishu.caretracev2.CareNoteType;
import com.krishu.caretracev2.DTO.CareNoteRequest;
import com.krishu.caretracev2.DTO.CareNoteResponse;
import com.krishu.caretracev2.DTO.PatientCareNoteResponse;
import com.krishu.caretracev2.Service.CareNoteService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/carenote")
public class CareNoteController {

    private final CareNoteService noteService;

    public CareNoteController(CareNoteService noteService){
        this.noteService=noteService;
    }

    @PostMapping("/addNote/{patientId}")
    public ResponseEntity<CareNoteResponse> add_note(
            @PathVariable String patientId,
            @RequestBody CareNoteRequest request,
            Authentication authentication){
        return ResponseEntity.ok(noteService.addNote(patientId,request,authentication));
    }

    @PutMapping("/updateNote/{patientId}/{noteId}")
    public ResponseEntity<CareNoteResponse> update_note(
            @PathVariable String patientId,
            @PathVariable String noteId,
            @RequestBody CareNoteRequest request,
            Authentication authentication){
        return ResponseEntity.ok(noteService.updateNote(patientId,noteId,request,authentication));
    }

    @DeleteMapping("/deleteNote/{patientId}/{noteId}")
    public void delete_note(@PathVariable  String patientId,
                            @PathVariable String noteId,
                            Authentication authentication){
        noteService.deleteNote(patientId,noteId,authentication);
    }

    @GetMapping("/getNotes/{patientId}")
    public ResponseEntity<List<CareNoteResponse>> getNotes(
            @PathVariable String patientId,
            @RequestParam(value = "type",required = true) CareNoteType type,
            @RequestParam(value="personId",required=false) String personId,
            @RequestParam(value="from",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDateTime from,
            @RequestParam(value="to",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDateTime to,
            Authentication authentication){
        return ResponseEntity.ok(noteService.getNotes(patientId,type,personId,from,to,authentication));
    }

    @GetMapping("/me")
    public ResponseEntity<List<PatientCareNoteResponse>> getMySharedNotes(Authentication authentication){
        return ResponseEntity.ok(noteService.getMySharedNotes(authentication));
    }
}
