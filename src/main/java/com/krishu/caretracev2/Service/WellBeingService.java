package com.krishu.caretracev2.Service;

import com.krishu.caretracev2.*;
import com.krishu.caretracev2.CustomExceptions.NotFoundException;
import com.krishu.caretracev2.CustomExceptions.UnauthorizedException;
import com.krishu.caretracev2.DTO.WellBeingSummaryResponse;
import com.krishu.caretracev2.Model.*;
import com.krishu.caretracev2.Repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.IntStream;

@Service
public class WellBeingService {

    private final CareTakerRepo careTakerRepo;
    private final PatientRepo patientRepo;
    private final RoutineCompletionRepo routineCompletionRepo;
    private final MedicationAdministrationRepo medicationAdministrationRepo;
    private final AlertRepo alertRepo;
    private final CareNoteRepo careNoteRepo;

    public WellBeingService(
            CareTakerRepo careTakerRepo,
            PatientRepo patientRepo,
            RoutineCompletionRepo routineCompletionRepo,
            MedicationAdministrationRepo medicationAdministrationRepo,
            AlertRepo alertRepo,
            CareNoteRepo careNoteRepo){
        this.careTakerRepo=careTakerRepo;
        this.patientRepo=patientRepo;
        this.routineCompletionRepo = routineCompletionRepo;
        this.medicationAdministrationRepo = medicationAdministrationRepo;
        this.alertRepo = alertRepo;
        this.careNoteRepo=careNoteRepo;
    }

    private static final int MAX_DAYS=90;

    @Value("${wellbeing.late.minutes}")
    private long lateMinutes;

    public WellBeingSummaryResponse getPatientSummary(
            String patientId,
            LocalDate from,
            LocalDate to,
            Authentication authentication){
        careTakerAuthentication(patientId,authentication);
        LocalDate start=(from!=null)?from:LocalDate.now().minusDays(30);
        LocalDate end=(to!=null)?to:LocalDate.now();
        if(start.isAfter(end)){
            throw new IllegalArgumentException("'from' must not be after 'to'");
        }
        if(ChronoUnit.DAYS.between(start,end)>MAX_DAYS){
            throw new IllegalArgumentException("The period can be at most "+MAX_DAYS+" days");
        }
        return buildSummary(patientId,start,end);
    }

    private WellBeingSummaryResponse buildSummary(
            String patientId,
            LocalDate from,
            LocalDate to){
        LocalDateTime start=from.atStartOfDay().minusSeconds(1);
        LocalDateTime end=to.plusDays(1).atStartOfDay();

        WellBeingSummaryResponse response=new WellBeingSummaryResponse();
        response.setPatientId(patientId);
        response.setFrom(start);
        response.setTo(end);
        response.setGeneratedAt(LocalDateTime.now());
        response.setRoutineSummary(generateRoutineSummary(routineCompletionRepo.
                findByPatientIdAndScheduledAtBetween(patientId,start,end)));
        response.setMedicationSummary(generateMedicationSummary(medicationAdministrationRepo.
                findByPatientIdAndScheduledAtBetweenOrderByScheduledAtDesc(patientId,start,end)));
        response.setAlertSummary(summarizeAlerts(alertRepo.
                findByPatientIdAndCreatedAtBetween(patientId,start,end)));
        response.setObservationSummary(summarizeObservations(
                careNoteRepo.findByPatientIdAndOccurredAtBetweenOrderByOccurredAtDesc(patientId,start,end)));
        return response;
    }

    private WellBeingSummaryResponse.RoutineSummary generateRoutineSummary(List<RoutineCompletion> list){
        long completed=0;
        long missed=0;
        long pending=0;
        long confirmed=0;
        Map<ActivityType,WellBeingSummaryResponse.TypeStats> byType=new EnumMap<>(ActivityType.class);
        for(RoutineCompletion curr:list){
            ActivityType type=(curr.getActivityType()!=null)?curr.getActivityType():ActivityType.OTHER;

            WellBeingSummaryResponse.TypeStats stats=byType.
                    computeIfAbsent(type,t->new WellBeingSummaryResponse.TypeStats());
            if(curr.getCompletionStatus()== CompletionStatus.COMPLETED){
                completed++;
                stats.setCompleted(stats.getCompleted()+1);
                if(curr.getCareTakerConfirmed()){
                    confirmed++;
                }
            }else if(curr.getCompletionStatus()==CompletionStatus.MISSED){
                missed++;
                stats.setMissed(stats.getMissed()+1);
            }else if(curr.getCompletionStatus()==CompletionStatus.PENDING){
                pending++;
            }
        }
        WellBeingSummaryResponse.RoutineSummary summary=new WellBeingSummaryResponse.RoutineSummary();
        summary.setTotal(list.size());
        summary.setCompleted(completed);
        summary.setMissed(missed);
        summary.setPending(pending);
        summary.setConfirmedByCareTaker(confirmed);
        summary.setCompletionRate(rate(completed,missed));
        summary.setByActivityType(byType);
        return summary;
    }

    private WellBeingSummaryResponse.MedicationSummary generateMedicationSummary(
            List<MedicationAdministration> list){
        long taken=0;
        long missed=0;
        long pending=0;
        long late=0;

        Map<String,WellBeingSummaryResponse.MedicationStats> byMedication=new LinkedHashMap<>();
        for(MedicationAdministration curr:list){
            WellBeingSummaryResponse.MedicationStats stats=byMedication.
                    computeIfAbsent(curr.getMedicationId(),id->{
                WellBeingSummaryResponse.MedicationStats s=new WellBeingSummaryResponse.MedicationStats();
                s.setMedicationId(id);
                s.setName(curr.getMedicationName());
                return s;
            });

            if(curr.getStatus()== AdministrationStatus.TAKEN){
                taken++;
                stats.setTaken(stats.getTaken()+1);
                if(curr.getTakenAt()!=null && curr.getTakenAt().
                        isAfter(curr.getScheduledAt().plusMinutes(lateMinutes))){
                    late++;
                }
            }else if(curr.getStatus()==AdministrationStatus.MISSED){
                missed++;
                stats.setMissed(stats.getMissed()+1);
            }else if(curr.getStatus()==AdministrationStatus.PENDING){
                pending++;
            }
        }
        byMedication.values().forEach(s->s.setAdherenceRate(rate(s.getTaken(),s.getMissed())));

        WellBeingSummaryResponse.MedicationSummary summary=new WellBeingSummaryResponse.MedicationSummary();
        summary.setTotalDoses(list.size());
        summary.setTaken(taken);
        summary.setMissed(missed);
        summary.setPending(pending);
        summary.setTakenLate(late);
        summary.setAdherenceRate(rate(taken,missed));
        summary.setMedicationStats(new ArrayList<>(byMedication.values()));
        return summary;
    }

    private WellBeingSummaryResponse.AlertSummary summarizeAlerts(List<Alert> list){
        WellBeingSummaryResponse.AlertSummary summary=new WellBeingSummaryResponse.AlertSummary();
        summary.setTotal(list.size());
        summary.setSos(list.stream().filter(a->a.getType()==AlertType.SOS).count());
        summary.setGeofenceBreach(list.stream().filter(a->a.getType()== AlertType.GEOFENCE_BREACH).count());
        summary.setStillActive(list.stream().filter(a->a.getStatus()== AlertStatus.ACTIVE).count());
        return summary;
    }

    private Double rate(long good, long bad){
        long total=good+bad;
        return (total==0)?null:Math.round(1000.0*good/total)/10.0;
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

    private WellBeingSummaryResponse.ObservationSummary summarizeObservations(List<CareNote> notes){
        long total=0;
        Map<ObservationCategory,List<CareNote>> grouped=
                new EnumMap<>(ObservationCategory.class);
        for(CareNote note:notes){
            if(!note.getType().equals(CareNoteType.OBSERVATION)){
                continue;
            }
            ObservationCategory category=(note.getCategory()!=null)?note.getCategory():ObservationCategory.OTHER;
            grouped.computeIfAbsent(category,k->new ArrayList<>()).add(note);
        }

        WellBeingSummaryResponse.ObservationSummary summary=new WellBeingSummaryResponse.ObservationSummary();
        for(Map.Entry<ObservationCategory,List<CareNote>> entry:grouped.entrySet()){
            List<CareNote> list=entry.getValue();
            WellBeingSummaryResponse.CategoryStats stats=new WellBeingSummaryResponse.CategoryStats();
            stats.setCount(list.size());
            stats.setAverageRating(average(list.stream().map(CareNote::getRating)
                    .filter(Objects::nonNull).mapToInt(Integer::intValue)));
            stats.setAverageDurationMinutes(average(list.stream()
                    .map(CareNote::getDurationMinutes).filter(Objects::nonNull).mapToInt(Integer::intValue)));
            summary.getByCategory().put(entry.getKey(),stats);
            total+=list.size();
        }
        summary.setTotal(total);
        return summary;
    }

    private Double average(IntStream values){
        OptionalDouble result=values.average();
        return result.isPresent()?Math.round(result.getAsDouble()*10)/10.0:null;
    }
}
