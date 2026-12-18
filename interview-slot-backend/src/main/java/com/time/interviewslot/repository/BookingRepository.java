package com.time.interviewslot.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.time.interviewslot.model.Booking;
import com.time.interviewslot.model.BookingStatus;

public interface BookingRepository extends MongoRepository<Booking, String> {
    Optional<Booking> findByCandidateIdAndStatus(String candidateId, BookingStatus status);

    List<Booking> findByCandidateId(String candidateId, Sort sort);

    List<Booking> findByStatus(BookingStatus status, Sort sort);
}
