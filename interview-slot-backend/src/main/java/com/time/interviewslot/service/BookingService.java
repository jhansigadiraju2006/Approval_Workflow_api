package com.time.interviewslot.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.time.interviewslot.dto.BookingResponse;
import com.time.interviewslot.exception.ApiException;
import com.time.interviewslot.model.Booking;
import com.time.interviewslot.model.BookingStatus;
import com.time.interviewslot.model.Slot;
import com.time.interviewslot.model.SlotStatus;
import com.time.interviewslot.model.User;
import com.time.interviewslot.repository.BookingRepository;
import com.time.interviewslot.repository.SlotRepository;

@Service
public class BookingService {

    private static final Sort BY_SLOT_TIME = Sort.by(Sort.Direction.DESC, "slotDate", "slotStartTime");

    private final BookingRepository bookingRepository;
    private final SlotRepository slotRepository;
    private final MongoTemplate mongoTemplate;
    private final Clock clock;

    public BookingService(BookingRepository bookingRepository, SlotRepository slotRepository,
                          MongoTemplate mongoTemplate, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.slotRepository = slotRepository;
        this.mongoTemplate = mongoTemplate;
        this.clock = clock;
    }

    /**
     * Books a slot for a candidate.
     * Rule 1 (critical): a candidate may hold only ONE active booking -> 409 otherwise.
     * Rule 2: a slot can be taken by only one candidate -> claimed with an atomic
     *         findAndModify (status AVAILABLE -> BOOKED), so concurrent requests cannot double-book.
     * The unique partial index on bookings(candidateId, status=ACTIVE) is the final safety net.
     */
    public BookingResponse book(User candidate, String slotId) {
        LocalDateTime now = LocalDateTime.now(clock);

        Optional<Booking> existing = bookingRepository.findByCandidateIdAndStatus(candidate.getId(), BookingStatus.ACTIVE);
        if (existing.isPresent()) {
            Booking current = existing.get();
            if (current.slotEndDateTime().isBefore(now)) {
                // The earlier interview is over, so it is no longer "active".
                current.setStatus(BookingStatus.COMPLETED);
                bookingRepository.save(current);
            } else {
                throw new ApiException(HttpStatus.CONFLICT,
                        "You already have an active interview slot. Cancel it before booking another one");
            }
        }

        Slot slot = slotRepository.findById(slotId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Slot not found"));
        if (!slot.startDateTime().isAfter(now)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This slot has already started or passed");
        }

        Query claim = new Query(Criteria.where("id").is(slotId).and("status").is(SlotStatus.AVAILABLE));
        Update claimUpdate = new Update().set("status", SlotStatus.BOOKED).set("bookedByCandidateId", candidate.getId());
        Slot claimed = mongoTemplate.findAndModify(claim, claimUpdate,
                FindAndModifyOptions.options().returnNew(true), Slot.class);
        if (claimed == null) {
            throw new ApiException(HttpStatus.CONFLICT, "This slot is no longer available");
        }

        Booking booking = new Booking();
        booking.setSlotId(claimed.getId());
        booking.setCandidateId(candidate.getId());
        booking.setCandidateName(candidate.getName());
        booking.setCandidateEmail(candidate.getEmail());
        booking.setRecruiterId(claimed.getRecruiterId());
        booking.setRecruiterName(claimed.getRecruiterName());
        booking.setSlotDate(claimed.getDate());
        booking.setSlotStartTime(claimed.getStartTime());
        booking.setSlotEndTime(claimed.getEndTime());
        booking.setStatus(BookingStatus.ACTIVE);
        booking.setBookedAt(Instant.now());

        try {
            return BookingResponse.from(bookingRepository.save(booking));
        } catch (DuplicateKeyException e) {
            // A parallel request already created an active booking for this candidate: undo the claim.
            releaseSlot(claimed.getId());
            throw new ApiException(HttpStatus.CONFLICT,
                    "You already have an active interview slot. Cancel it before booking another one");
        } catch (RuntimeException e) {
            releaseSlot(claimed.getId());
            throw e;
        }
    }

    public BookingResponse cancel(User candidate, String bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
        if (!booking.getCandidateId().equals(candidate.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only cancel your own booking");
        }
        Query q = new Query(Criteria.where("id").is(bookingId).and("status").is(BookingStatus.ACTIVE));
        Update u = new Update().set("status", BookingStatus.CANCELLED).set("cancelledAt", Instant.now());
        Booking cancelled = mongoTemplate.findAndModify(q, u, FindAndModifyOptions.options().returnNew(true), Booking.class);
        if (cancelled == null) {
            throw new ApiException(HttpStatus.CONFLICT, "Only an active booking can be cancelled");
        }
        releaseSlot(cancelled.getSlotId());
        return BookingResponse.from(cancelled);
    }

    /** The candidate's current ACTIVE booking (booking status / slot details). */
    public BookingResponse myActive(User candidate) {
        Booking b = bookingRepository.findByCandidateIdAndStatus(candidate.getId(), BookingStatus.ACTIVE)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "You have no active booking"));
        return BookingResponse.from(b);
    }

    public List<BookingResponse> myBookings(User candidate) {
        return bookingRepository.findByCandidateId(candidate.getId(), BY_SLOT_TIME).stream()
                .map(BookingResponse::from).toList();
    }

    /** Recruiter overview: all candidate bookings, optionally filtered by status. */
    public List<BookingResponse> all(BookingStatus status) {
        List<Booking> list = (status == null)
                ? bookingRepository.findAll(BY_SLOT_TIME)
                : bookingRepository.findByStatus(status, BY_SLOT_TIME);
        return list.stream().map(BookingResponse::from).toList();
    }

    private void releaseSlot(String slotId) {
        Query q = new Query(Criteria.where("id").is(slotId));
        Update u = new Update().set("status", SlotStatus.AVAILABLE).unset("bookedByCandidateId");
        mongoTemplate.updateFirst(q, u, Slot.class);
    }
}
