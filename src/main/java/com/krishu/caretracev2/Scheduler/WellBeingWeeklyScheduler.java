package com.krishu.caretracev2.Scheduler;

import com.krishu.caretracev2.Model.Patient;
import com.krishu.caretracev2.ReportSource;
import com.krishu.caretracev2.Repository.PatientRepo;
import com.krishu.caretracev2.Service.WellBeingReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class WellBeingWeeklyScheduler {
    private final PatientRepo patientRepo;
    private final WellBeingReportService reportService;

    private static final Logger log = LoggerFactory.getLogger(RoutineOccurrenceScheduler.class);

    public WellBeingWeeklyScheduler(
            PatientRepo patientRepo,
            WellBeingReportService reportService){
        this.patientRepo=patientRepo;
        this.reportService=reportService;
    }

    @Scheduled(cron = "0 0 6 * * SUN")
    public void weeklyWellBeingReportGenerator(){
        LocalDate sunday=LocalDate.now();
        LocalDate prevSunday=sunday.minusDays(7);

        for(Patient patient:patientRepo.findAll()){
            try{
                reportService.generateReport(patient.getId(),prevSunday,sunday.minusDays(1),null,
                        ReportSource.AUTOMATIC,true);
            }catch (RuntimeException e){
                log.warn("Could not create weekly report for patient {}: {}",patient.getId(),e.getMessage());
            }
        }
    }
}
