package com.time.interviewslot.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

import com.time.interviewslot.model.Booking;
import com.time.interviewslot.model.BookingStatus;

public record BookingResponse(String id, String slotId, String candidateId, String candidateName,
                              String candidateEmail, String recruiterId, String recruiterName,
                              LocalDate slotDate, LocalTime slotStartTime, LocalTime slotEndTime,
                              BookingStatus status, Instant bookedAt, Instant cancelledAt) {
    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getId(), b.getSlotId(), b.getCandidateId(), b.getCandidateName(),
                b.getCandidateEmail(), b.getRecruiterId(), b.getRecruiterName(), b.getSlotDate(),
                b.getSlotStartTime(), b.getSlotEndTime(), b.getStatus(), b.getBookedAt(), b.getCancelledAt());
    }
}
