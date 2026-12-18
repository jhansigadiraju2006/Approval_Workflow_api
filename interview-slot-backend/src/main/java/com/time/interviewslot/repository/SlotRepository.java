package com.time.interviewslot.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.time.interviewslot.model.Slot;
import com.time.interviewslot.model.SlotStatus;

public interface SlotRepository extends MongoRepository<Slot, String> {
    List<Slot> findByStatus(SlotStatus status, Sort sort);

    List<Slot> findByRecruiterId(String recruiterId, Sort sort);

    List<Slot> findByRecruiterIdAndDate(String recruiterId, LocalDate date);
}
