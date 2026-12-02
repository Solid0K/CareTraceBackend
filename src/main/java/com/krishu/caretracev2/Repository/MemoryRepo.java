package com.krishu.caretracev2.Repository;

import com.krishu.caretracev2.Model.Memory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface MemoryRepo extends MongoRepository<Memory, String> {

    List<Memory> findByPatientIdAndArchivedNotOrderByCreatedAtDesc(String patientId, boolean archived);

    Optional<Memory> findByIdAndPatientId(String id, String patientId);
}
// this repo is for the memory part of the memory and known world 
// we use patient id as serach criteria to get all the memories of a particular patient and also we use archived as a search criteria to get all the memories which are not archived.
// and we sort everything descending ensuring latest comes at top 