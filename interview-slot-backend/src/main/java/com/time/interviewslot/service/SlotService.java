package com.time.interviewslot.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.time.interviewslot.dto.SlotRequest;
import com.time.interviewslot.dto.SlotResponse;
import com.time.interviewslot.exception.ApiException;
import com.time.interviewslot.model.Slot;
import com.time.interviewslot.model.SlotStatus;
import com.time.interviewslot.model.User;
import com.time.interviewslot.repository.SlotRepository;

@Service
public class SlotService {

    private static final Sort BY_TIME = Sort.by("date", "startTime");

    private final SlotRepository slotRepository;
    private final MongoTemplate mongoTemplate;
    private final Clock clock;

    public SlotService(SlotRepository slotRepository, MongoTemplate mongoTemplate, Clock clock) {
        this.slotRepository = slotRepository;
        this.mongoTemplate = mongoTemplate;
        this.clock = clock;
    }

    public SlotResponse create(User recruiter, SlotRequest req) {
        validate(req, recruiter.getId(), null);
        Slot slot = new Slot(recruiter.getId(), recruiter.getName(), req.date(), req.startTime(), req.endTime());
        return SlotResponse.from(slotRepository.save(slot));
    }

    /** Slots that are AVAILABLE in the database right now and have not started yet. */
    public List<SlotResponse> listAvailable() {
        LocalDateTime now = LocalDateTime.now(clock);
        return slotRepository.findByStatus(SlotStatus.AVAILABLE, BY_TIME).stream()
                .filter(s -> s.startDateTime().isAfter(now))
                .map(SlotResponse::from)
                .toList();
    }

    public List<SlotResponse> listMine(User recruiter) {
        return slotRepository.findByRecruiterId(recruiter.getId(), BY_TIME).stream()
                .map(SlotResponse::from).toList();
    }

    public SlotResponse update(User recruiter, String slotId, SlotRequest req) {
        Slot existing = findOwned(recruiter, slotId);
        if (existing.getStatus() != SlotStatus.AVAILABLE) {
            throw new ApiException(HttpStatus.CONFLICT, "A booked slot cannot be modified");
        }
        validate(req, recruiter.getId(), slotId);
        Query q = new Query(Criteria.where("id").is(slotId).and("status").is(SlotStatus.AVAILABLE));
        Update u = new Update().set("date", req.date()).set("startTime", req.startTime()).set("endTime", req.endTime());
        Slot updated = mongoTemplate.findAndModify(q, u, FindAndModifyOptions.options().returnNew(true), Slot.class);
        if (updated == null) {
            throw new ApiException(HttpStatus.CONFLICT, "Slot was booked in the meantime and cannot be modified");
        }
        return SlotResponse.from(updated);
    }

    public void delete(User recruiter, String slotId) {
        Slot existing = findOwned(recruiter, slotId);
        if (existing.getStatus() != SlotStatus.AVAILABLE) {
            throw new ApiException(HttpStatus.CONFLICT, "A booked slot cannot be deleted");
        }
        Query q = new Query(Criteria.where("id").is(slotId).and("status").is(SlotStatus.AVAILABLE));
        Slot removed = mongoTemplate.findAndRemove(q, Slot.class);
        if (removed == null) {
            throw new ApiException(HttpStatus.CONFLICT, "Slot was booked in the meantime and cannot be deleted");
        }
    }

    private Slot findOwned(User recruiter, String slotId) {
        Slot slot = slotRepository.findById(slotId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Slot not found"));
        if (!slot.getRecruiterId().equals(recruiter.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only manage your own slots");
        }
        return slot;
    }

    private void validate(SlotRequest req, String recruiterId, String ignoreSlotId) {
        if (!req.endTime().isAfter(req.startTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "endTime must be after startTime");
        }
        if (!LocalDateTime.of(req.date(), req.startTime()).isAfter(LocalDateTime.now(clock))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Slot must be in the future");
        }
        boolean overlaps = slotRepository.findByRecruiterIdAndDate(recruiterId, req.date()).stream()
                .filter(s -> ignoreSlotId == null || !s.getId().equals(ignoreSlotId))
                .anyMatch(s -> s.getStartTime().isBefore(req.endTime()) && req.startTime().isBefore(s.getEndTime()));
        if (overlaps) {
            throw new ApiException(HttpStatus.CONFLICT, "Slot overlaps with one of your existing slots");
        }
    }
}
