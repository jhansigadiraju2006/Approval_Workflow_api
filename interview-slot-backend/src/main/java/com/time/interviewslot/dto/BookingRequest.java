package com.time.interviewslot.dto;

import jakarta.validation.constraints.NotBlank;

public record BookingRequest(@NotBlank(message = "slotId is required") String slotId) {
}
