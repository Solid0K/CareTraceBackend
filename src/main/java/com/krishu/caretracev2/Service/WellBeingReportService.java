package com.krishu.caretracev2.Service;

import com.krishu.caretracev2.CustomExceptions.NotFoundException;
import com.krishu.caretracev2.CustomExceptions.NotRelatedException;
import com.krishu.caretracev2.CustomExceptions.UnauthorizedException;
import com.krishu.caretracev2.DTO.WellBeingComparisonResponse;
import com.krishu.caretracev2.DTO.WellBeingReportListItem;
import com.krishu.caretracev2.DTO.WellBeingReportResponse;
import com.krishu.caretracev2.DTO.WellBeingSummaryResponse;
import com.krishu.caretracev2.Model.CareTaker;
import com.krishu.caretracev2.Model.WellBeingReport;
import com.krishu.caretracev2.ReportSource;
import com.krishu.caretracev2.Repository.CareTakerRepo;
import com.krishu.caretracev2.Repository.PatientRepo;
import com.krishu.caretracev2.Repository.WellBeingReportRepo;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class WellBeingReportService {

    private final WellBeingService wellBeingService;
    private final WellBeingReportRepo reportRepo;
    private final PatientRepo patientRepo;
    private final CareTakerRepo careTakerRepo;

    public WellBeingReportService(
            WellBeingService wellBeingService,
            WellBeingReportRepo reportRepo,
            PatientRepo patientRepo,
            CareTakerRepo careTakerRepo){
        this.wellBeingService=wellBeingService;
        this.reportRepo=reportRepo;
        this.patientRepo=patientRepo;
        this.careTakerRepo=careTakerRepo;
    }

    public WellBeingReport generateReport(
            String patientId,
            LocalDate from,
            LocalDate to,
            String userId,
            ReportSource source,
            boolean skipIfEmpty){
        WellBeingComparisonResponse comparison=wellBeingService.buildComparison(patientId,from,to);
        if(skipIfEmpty && isEmpty(comparison.getCurrent())){
            return null;
        }

        WellBeingReport report=new WellBeingReport();
        report.setPatientId(patientId);
        report.setPeriodFrom(comparison.getCurrentFrom());
        report.setPeriodTo(comparison.getCurrentTo());
        report.setPreviousFrom(comparison.getPreviousFrom());
        report.setPreviousTo(comparison.getPreviousTo());
        report.setGeneratedAt(comparison.getGeneratedAt());
        report.setSource(source);
        report.setGeneratedByUserId(userId);
        report.setSummary(comparison.getCurrent());
        report.setInsights(comparison.getInsightResponses());
        report.setComparisonNote(comparison.getNote());

        return reportRepo.save(report);
    }

    public WellBeingReportResponse createManualReport(
            String patientId,
            LocalDate from,
            LocalDate to,
            Authentication authentication){
        careTakerAuthentication(patientId,authentication);
        LocalDate start=(from!=null)?from:LocalDate.now().minusDays(6);
        LocalDate end=(to!=null)?to:LocalDate.now();
        wellBeingService.validatePeriod(start,end);
        return toResponse(generateReport(patientId,start,end,authentication.getName(),
                ReportSource.MANUAL,false));
    }

    public List<WellBeingReportListItem> getReports(
            String patientId,
            LocalDate from,
            LocalDate to,
            ReportSource source,
            Authentication authentication){
        careTakerAuthentication(patientId,authentication);
        LocalDate end=(to!=null)?to:LocalDate.now();
        LocalDate start=(from!=null)?from:end.minusDays(180);
        return reportRepo.findByPatientIdAndPeriodToBetweenOrderByPeriodToDescGeneratedAtDesc(
                        patientId,start.minusDays(1),end.plusDays(1)).stream()
                .filter(r->source==null || r.getSource()==source)
                .limit(100)
                .map(this::toListItem)
                .toList();
    }

    public WellBeingReportResponse getReport(String patientId, String reportId, Authentication authentication){
        careTakerAuthentication(patientId,authentication);
        WellBeingReport report=reportRepo.findById(reportId)
                .orElseThrow(()->new NotFoundException("Report not found"));
        if(!patientId.equals(report.getPatientId())){
            throw new NotRelatedException("This report does not belong to this patient");
        }
        return toResponse(report);
    }

    private boolean isEmpty(WellBeingSummaryResponse summary){
        return summary.getRoutineSummary().getTotal()==0
                && summary.getMedicationSummary().getTotalDoses()==0
                && summary.getAlertSummary().getTotal()==0
                && summary.getObservationSummary().getTotal()==0;
    }

    private void careTakerAuthentication(String patientId,Authentication authentication){
        CareTaker careTaker=careTakerRepo.findByUserId(authentication.getName())
                .orElseThrow(()->new NotFoundException("CareTaker not found"));
        if(!patientRepo.existsById(patientId)){
            throw new NotFoundException("No such patient found");
        }
        if(!careTaker.getPatientIds().contains(patientId)){
            throw new UnauthorizedException("You are not authorized for this patient");
        }
    }

    private WellBeingReportResponse toResponse(WellBeingReport report){
        WellBeingReportResponse response=new WellBeingReportResponse();
        response.setId(report.getId());
        response.setPatientId(report.getPatientId());
        response.setPeriodFrom(report.getPeriodFrom());
        response.setPeriodTo(report.getPeriodTo());
        response.setPreviousFrom(report.getPreviousFrom());
        response.setPreviousTo(report.getPreviousTo());
        response.setGeneratedAt(report.getGeneratedAt());
        response.setSource(report.getSource());
        response.setSummary(report.getSummary());
        response.setInsights(report.getInsights());
        response.setComparisonNote(report.getComparisonNote());
        return response;
    }

    private WellBeingReportListItem toListItem(WellBeingReport report){
        WellBeingReportListItem listItem=new WellBeingReportListItem();
        listItem.setId(report.getId());
        listItem.setGeneratedAt(report.getGeneratedAt());
        listItem.setInsightCount((int)report.getSummary().getObservationSummary().getTotal());
        listItem.setMedicationAdherenceRate(report.getSummary().getMedicationSummary().getAdherenceRate());
        listItem.setRoutineCompletionRate(report.getSummary().getRoutineSummary().getCompletionRate());
        listItem.setSource(report.getSource());
        listItem.setPeriodFrom(report.getPeriodFrom());
        listItem.setPeriodTo(report.getPeriodTo());

        return listItem;
    }
}
