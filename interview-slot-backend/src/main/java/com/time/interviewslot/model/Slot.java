package com.time.interviewslot.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "slots")
@CompoundIndex(name = "recruiter_date_idx", def = "{'recruiterId': 1, 'date': 1}")
public class Slot {

    @Id
    private String id;
    private String recruiterId;
    private String recruiterName;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private SlotStatus status;
    private String bookedByCandidateId;
    private Instant createdAt;

    public Slot() {
    }

    public Slot(String recruiterId, String recruiterName, LocalDate date, LocalTime startTime, LocalTime endTime) {
        this.recruiterId = recruiterId;
        this.recruiterName = recruiterName;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = SlotStatus.AVAILABLE;
        this.createdAt = Instant.now();
    }

    public LocalDateTime startDateTime() {
        return LocalDateTime.of(date, startTime);
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRecruiterId() { return recruiterId; }
    public void setRecruiterId(String recruiterId) { this.recruiterId = recruiterId; }
    public String getRecruiterName() { return recruiterName; }
    public void setRecruiterName(String recruiterName) { this.recruiterName = recruiterName; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public SlotStatus getStatus() { return status; }
    public void setStatus(SlotStatus status) { this.status = status; }
    public String getBookedByCandidateId() { return bookedByCandidateId; }
    public void setBookedByCandidateId(String bookedByCandidateId) { this.bookedByCandidateId = bookedByCandidateId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
