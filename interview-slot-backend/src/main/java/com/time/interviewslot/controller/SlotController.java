package com.time.interviewslot.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.time.interviewslot.dto.SlotRequest;
import com.time.interviewslot.dto.SlotResponse;
import com.time.interviewslot.model.User;
import com.time.interviewslot.service.SlotService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/slots")
public class SlotController {

    private final SlotService slotService;

    public SlotController(SlotService slotService) {
        this.slotService = slotService;
    }

    /** CANDIDATE: slots that are currently available (read live from the database). */
    @GetMapping("/available")
    @PreAuthorize("hasRole('CANDIDATE')")
    public List<SlotResponse> available() {
        return slotService.listAvailable();
    }

    /** RECRUITER: create a slot. */
    @PostMapping
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<SlotResponse> create(@AuthenticationPrincipal User user, @Valid @RequestBody SlotRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(slotService.create(user, req));
    }

    /** RECRUITER: list own slots (AVAILABLE and BOOKED). */
    @GetMapping("/my")
    @PreAuthorize("hasRole('RECRUITER')")
    public List<SlotResponse> mine(@AuthenticationPrincipal User user) {
        return slotService.listMine(user);
    }

    /** RECRUITER: reschedule an unbooked slot. */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('RECRUITER')")
    public SlotResponse update(@AuthenticationPrincipal User user, @PathVariable String id,
                               @Valid @RequestBody SlotRequest req) {
        return slotService.update(user, id, req);
    }

    /** RECRUITER: delete an unbooked slot. */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('RECRUITER')")
    public Map<String, String> delete(@AuthenticationPrincipal User user, @PathVariable String id) {
        slotService.delete(user, id);
        return Map.of("message", "Slot deleted");
    }
}
