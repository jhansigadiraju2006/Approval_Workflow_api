package com.time.interviewslot;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class InterviewSlotApplication {

    public static void main(String[] args) {
        // Dates/times are stored as plain local values; pinning the JVM zone to UTC
        // makes the MongoDB round-trip of LocalDate/LocalTime lossless on any host.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(InterviewSlotApplication.class, args);
    }
}
