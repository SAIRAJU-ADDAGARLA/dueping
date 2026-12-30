package com.dueping.repository;

import com.dueping.entity.ActivityLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
    List<ActivityLog> findByBusinessIdOrderByCreatedAtDesc(Long businessId, Pageable pageable);
}
