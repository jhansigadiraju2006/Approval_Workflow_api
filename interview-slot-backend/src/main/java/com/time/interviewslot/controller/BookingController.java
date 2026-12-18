package com.time.interviewslot.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.time.interviewslot.dto.BookingRequest;
import com.time.interviewslot.dto.BookingResponse;
import com.time.interviewslot.model.BookingStatus;
import com.time.interviewslot.model.User;
import com.time.interviewslot.service.BookingService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /** CANDIDATE: book a slot (rejected with 409 if the candidate already has an active slot). */
    @PostMapping
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<BookingResponse> book(@AuthenticationPrincipal User user,
                                                @Valid @RequestBody BookingRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.book(user, req.slotId()));
    }

    /** CANDIDATE: booking history with status. */
    @GetMapping("/my")
    @PreAuthorize("hasRole('CANDIDATE')")
    public List<BookingResponse> myBookings(@AuthenticationPrincipal User user) {
        return bookingService.myBookings(user);
    }

    /** CANDIDATE: current active booking details (404 if none). */
    @GetMapping("/my/active")
    @PreAuthorize("hasRole('CANDIDATE')")
    public BookingResponse myActive(@AuthenticationPrincipal User user) {
        return bookingService.myActive(user);
    }

    /** CANDIDATE: cancel own active booking (frees the slot again). */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('CANDIDATE')")
    public BookingResponse cancel(@AuthenticationPrincipal User user, @PathVariable String id) {
        return bookingService.cancel(user, id);
    }

    /** RECRUITER: all candidate bookings, optional ?status=ACTIVE|CANCELLED|COMPLETED. */
    @GetMapping
    @PreAuthorize("hasRole('RECRUITER')")
    public List<BookingResponse> all(@RequestParam(required = false) BookingStatus status) {
        return bookingService.all(status);
    }
}
