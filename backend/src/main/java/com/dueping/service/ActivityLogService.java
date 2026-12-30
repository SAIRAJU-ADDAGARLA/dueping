package com.dueping.service;

import com.dueping.dto.dashboard.ActivityLogResponse;
import com.dueping.entity.ActivityLog;
import com.dueping.entity.Business;
import com.dueping.entity.enums.ActivityEventType;
import com.dueping.repository.ActivityLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    @Transactional
    public void record(Business business, ActivityEventType eventType, String entityType, Long entityId, String description) {
        ActivityLog log = ActivityLog.builder()
                .business(business)
                .eventType(eventType)
                .entityType(entityType)
                .entityId(entityId)
                .description(description)
                .build();
        activityLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<ActivityLogResponse> getRecent(Long businessId, int limit) {
        return activityLogRepository.findByBusinessIdOrderByCreatedAtDesc(businessId, PageRequest.of(0, limit))
                .stream()
                .map(log -> ActivityLogResponse.builder()
                        .id(log.getId())
                        .eventType(log.getEventType())
                        .entityType(log.getEntityType())
                        .entityId(log.getEntityId())
                        .description(log.getDescription())
                        .createdAt(log.getCreatedAt())
                        .build())
                .toList();
    }
}
