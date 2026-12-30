package com.dueping.dto.dashboard;

import com.dueping.entity.enums.ActivityEventType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
@AllArgsConstructor
public class ActivityLogResponse {
    private Long id;
    private ActivityEventType eventType;
    private String entityType;
    private Long entityId;
    private String description;
    private Instant createdAt;
}
