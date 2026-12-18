package com.time.interviewslot.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record SlotRequest(
        @NotNull(message = "date is required (yyyy-MM-dd)") LocalDate date,
        @NotNull(message = "startTime is required (HH:mm)") LocalTime startTime,
        @NotNull(message = "endTime is required (HH:mm)") LocalTime endTime) {
}
