package com.pawcare.repository;

import com.pawcare.model.StayReschedule;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StayRescheduleRepository extends JpaRepository<StayReschedule, Long> {
  List<StayReschedule> findByStayIdOrderByIdAsc(Long stayId);
}
