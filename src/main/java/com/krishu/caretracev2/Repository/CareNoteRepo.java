package com.krishu.caretracev2.Repository;

import com.krishu.caretracev2.Model.CareNote;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface CareNoteRepo extends MongoRepository<CareNote,String> {
    List<CareNote> findByPatientIdAndOccurredAtBetweenOrderByOccurredAtDesc(
            String patientId, LocalDateTime from, LocalDateTime to);
    List<CareNote> findTop50ByPatientIdAndSharedWithPatientTrueOrderByOccurredAtDesc(String patientId);
}
