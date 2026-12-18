package com.time.interviewslot.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import com.time.interviewslot.model.Slot;
import com.time.interviewslot.model.SlotStatus;

public record SlotResponse(String id, String recruiterId, String recruiterName, LocalDate date,
                           LocalTime startTime, LocalTime endTime, SlotStatus status) {
    public static SlotResponse from(Slot s) {
        return new SlotResponse(s.getId(), s.getRecruiterId(), s.getRecruiterName(), s.getDate(),
                s.getStartTime(), s.getEndTime(), s.getStatus());
    }
}
