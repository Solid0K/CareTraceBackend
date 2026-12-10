package com.krishu.caretracev2.Repository;

import com.krishu.caretracev2.Model.WellBeingReport;
import com.krishu.caretracev2.ReportSource;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.ReadPreference;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface WellBeingReportRepo extends MongoRepository<WellBeingReport,String> {
    List<WellBeingReport> findByPatientIdAndPeriodToBetweenOrderByPeriodToDescGeneratedAtDesc(
            String patientId, LocalDate from, LocalDate to);
    boolean existsByPatientIdAndPeriodFromAndPeriodToAndSource(
            String patientId, LocalDate from, LocalDate to, ReportSource source);
}
