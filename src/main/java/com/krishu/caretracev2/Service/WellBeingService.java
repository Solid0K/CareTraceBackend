package com.krishu.caretracev2.Service;

import com.krishu.caretracev2.*;
import com.krishu.caretracev2.CustomExceptions.NotFoundException;
import com.krishu.caretracev2.CustomExceptions.UnauthorizedException;
import com.krishu.caretracev2.DTO.InsightResponse;
import com.krishu.caretracev2.DTO.WellBeingComparisonResponse;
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

    @Value("${wellbeing.min.samples}")
    private Integer minSample;
    @Value("${wellbeing.rate.change.points}")
    private Integer rateChangePoints;
    @Value("${wellbeing.rating.change}")
    private Double ratingChange;
    @Value("${wellbeing.duration.change.minutes}")
    private Integer durationChangeMinutes;
    @Value("${wellbeing.alert.change}")
    private Integer alertChange;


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
        validatePeriod(start,end);
        return buildSummary(patientId,start,end);
    }

    public WellBeingComparisonResponse getComparison(String patientId, LocalDate from, LocalDate to,
                                                     Authentication authentication){
        careTakerAuthentication(patientId,authentication);
        LocalDate end=(to!=null)?to:LocalDate.now();
        LocalDate start=(from!=null)?from:end.minusDays(6);
        validatePeriod(start,end);
        return buildComparison(patientId,start,end);
    }

    public WellBeingComparisonResponse buildComparison(String patientId,LocalDate start,LocalDate end){
        long days=ChronoUnit.DAYS.between(start,end)+1;
        LocalDate previousEnd=start.minusDays(1);
        LocalDate previousStart=previousEnd.minusDays(days-1);
        WellBeingSummaryResponse current=buildSummary(patientId,start,end);
        WellBeingSummaryResponse previous=buildSummary(patientId,previousStart,previousEnd);
        String curText=start+" to "+end;
        String prevText=previousStart+" to "+previousEnd;

        List<InsightResponse> insights=new ArrayList<>();
        boolean comparable=false;     // true once at least one rate or rating had enough data on both sides

        compareAlerts(insights,InsightMetric.SOS_ALERTS,"SOS alerts",
                previous.getAlertSummary().getSos(),current.getAlertSummary().getSos(),curText,prevText);
        compareAlerts(insights,InsightMetric.GEOFENCE_BREACHES,"Safe-zone breach alerts",
                previous.getAlertSummary().getGeofenceBreach(),current.getAlertSummary().getGeofenceBreach(),curText,prevText);

        WellBeingSummaryResponse.MedicationSummary curMed=current.getMedicationSummary();
        WellBeingSummaryResponse.MedicationSummary prevMed=previous.getMedicationSummary();
        comparable|=compareRate(insights,InsightMetric.MEDICATION_ADHERENCE,null,"Medication adherence",
                prevMed.getTaken(),prevMed.getMissed(),curMed.getTaken(),curMed.getMissed(),curText,prevText);
        for(WellBeingSummaryResponse.MedicationStats stats:curMed.getMedicationStats()){
            prevMed.getMedicationStats().stream()
                    .filter(p->Objects.equals(p.getMedicationId(),stats.getMedicationId()))
                    .findFirst()
                    .ifPresent(p->compareRate(insights,InsightMetric.MEDICATION_ADHERENCE,stats.getName(),
                            stats.getName()+": doses taken",p.getTaken(),p.getMissed(),
                            stats.getTaken(),stats.getMissed(),curText,prevText));
        }

        WellBeingSummaryResponse.RoutineSummary curRoutine=current.getRoutineSummary();
        WellBeingSummaryResponse.RoutineSummary prevRoutine=previous.getRoutineSummary();
        comparable|=compareRate(insights,InsightMetric.ROUTINE_COMPLETION,null,"Routine completion",
                prevRoutine.getCompleted(),prevRoutine.getMissed(),
                curRoutine.getCompleted(),curRoutine.getMissed(),curText,prevText);
        for(Map.Entry<ActivityType,WellBeingSummaryResponse.TypeStats> e:curRoutine.getByActivityType().entrySet()){
            WellBeingSummaryResponse.TypeStats p=prevRoutine.getByActivityType().get(e.getKey());
            if(p!=null){
                String name=label(e.getKey());
                compareRate(insights,InsightMetric.ROUTINE_COMPLETION,name,name+" activities completed",
                        p.getCompleted(),p.getMissed(),
                        e.getValue().getCompleted(),e.getValue().getMissed(),curText,prevText);
            }
        }

        for(Map.Entry<ObservationCategory,WellBeingSummaryResponse.CategoryStats> e
                :current.getObservationSummary().getByCategory().entrySet()){
            WellBeingSummaryResponse.CategoryStats cur=e.getValue();
            WellBeingSummaryResponse.CategoryStats prev=previous.getObservationSummary().getByCategory().get(e.getKey());
            if(prev==null){
                continue;
            }
            String name=label(e.getKey());
            if(cur.getRatingCount()>=minSample && prev.getRatingCount()>=minSample){
                comparable=true;
                double change=cur.getAverageRating()-prev.getAverageRating();
                if(Math.abs(change)>=ratingChange){
                    insights.add(insight(InsightMetric.OBSERVATION_RATING,name,
                            change>0?InsightTrend.IMPROVED:InsightTrend.WORSENED,
                            prev.getAverageRating(),cur.getAverageRating(),
                            "Average "+name+" rating "+(change>0?"rose":"fell")+" from "
                                    +prev.getAverageRating()+" to "+cur.getAverageRating(),
                            based(cur.getRatingCount(),prev.getRatingCount(),"rated observations",curText,prevText)));
                }
            }
            boolean hasDuration=e.getKey()==ObservationCategory.SLEEP || e.getKey()==ObservationCategory.PHYSICAL_ACTIVITY;
            if(hasDuration && cur.getDurationCount()>=minSample && prev.getDurationCount()>=minSample){
                double change=cur.getAverageDurationMinutes()-prev.getAverageDurationMinutes();
                if(Math.abs(change)>=durationChangeMinutes){
                    insights.add(insight(e.getKey()==ObservationCategory.SLEEP?InsightMetric.SLEEP_DURATION
                                    :InsightMetric.ACTIVITY_DURATION,name,InsightTrend.CHANGED,
                            prev.getAverageDurationMinutes(),cur.getAverageDurationMinutes(),
                            "Average "+name+" time "+(change>0?"rose":"fell")+" from "
                                    +hm(prev.getAverageDurationMinutes())+" to "+hm(cur.getAverageDurationMinutes()),
                            based(cur.getDurationCount(),prev.getDurationCount(),"timed observations",curText,prevText)));
                }
            }
        }

        WellBeingComparisonResponse response=new WellBeingComparisonResponse();
        response.setPatientId(patientId);
        response.setCurrentFrom(start);
        response.setCurrentTo(end);
        response.setPreviousFrom(previousStart);
        response.setPreviousTo(previousEnd);
        response.setGeneratedAt(LocalDateTime.now());
        response.setInsightResponses(insights);
        response.setCurrent(current);
        response.setPrevious(previous);
        if(insights.isEmpty()){
            response.setNote(comparable?"No significant changes found between the two periods."
                    :"Not enough records in one or both periods to compare reliably.");
        }
        return response;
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
            stats.setRatingCount(list.stream().filter(n->n.getRating()!=null).count());
            stats.setDurationCount(list.stream().filter(n->n.getDurationMinutes()!=null).count());
            summary.getByCategory().put(entry.getKey(),stats);
            total+=list.size();
        }
        summary.setTotal(total);
        return summary;
    }

    private boolean compareRate(List<InsightResponse> out,InsightMetric metric,String subject,String label,
                                long prevGood,long prevBad,long curGood,long curBad,String curText,String prevText){
        long prevTotal=prevGood+prevBad, curTotal=curGood+curBad;
        if(prevTotal<minSample || curTotal<minSample){
            return false;
        }
        double prev=100.0*prevGood/prevTotal, cur=100.0*curGood/curTotal, change=cur-prev;
        if(Math.abs(change)>=rateChangePoints){
            out.add(insight(metric,subject,change>0?InsightTrend.IMPROVED:InsightTrend.WORSENED,
                    round1(prev),round1(cur),
                    label+" "+(change>0?"rose":"fell")+" from "+Math.round(prev)+"% to "+Math.round(cur)+"%",
                    based(curTotal,prevTotal,"finished records",curText,prevText)));
        }
        return true;
    }

    private void compareAlerts(List<InsightResponse> out, InsightMetric metric, String label,
                               long prev, long cur, String curText, String prevText){
        long diff=cur-prev;
        boolean notable=Math.abs(diff)>=alertChange || (prev==0 && cur>0);
        if(notable){
            out.add(insight(metric,null,diff>0?InsightTrend.WORSENED:InsightTrend.IMPROVED,
                    (double)prev,(double)cur,
                    label+" "+(diff>0?"increased":"decreased")+" from "+prev+" to "+cur,
                    "Alert records in "+curText+" compared with "+prevText));
        }
    }

    private InsightResponse insight(InsightMetric metric,String subject,InsightTrend trend,
                                    double prev,double cur,String message,String basedOn){
        InsightResponse r=new InsightResponse();
        r.setInsight(metric);
        r.setSubject(subject);
        r.setTrend(trend);
        r.setPreviousValue(prev);
        r.setCurrentValue(cur);
        r.setChange(round1(cur-prev));
        r.setMessage(message);
        r.setBasedOn(basedOn);
        return r;
    }

    private String based(long cur,long prev,String what,String curText,String prevText){
        return cur+" "+what+" in "+curText+" compared with "+prev+" in "+prevText;
    }
    private String label(Enum<?> value){ return value.name().toLowerCase().replace('_',' '); }
    private String hm(double minutes){ int m=(int)Math.round(minutes); return (m/60)+"h "+(m%60)+"m"; }
    private double round1(double v){ return Math.round(v*10)/10.0; }

    private Double average(IntStream values){
        OptionalDouble result=values.average();
        return result.isPresent()?Math.round(result.getAsDouble()*10)/10.0:null;
    }

    public void validatePeriod(LocalDate start,LocalDate end){
        if(start.isAfter(end)){
            throw new IllegalArgumentException("'from' must not be after 'to'");
        }
        if(ChronoUnit.DAYS.between(start,end)>MAX_DAYS){
            throw new IllegalArgumentException("The period can be at most "+MAX_DAYS+" days");
        }
    }
}
