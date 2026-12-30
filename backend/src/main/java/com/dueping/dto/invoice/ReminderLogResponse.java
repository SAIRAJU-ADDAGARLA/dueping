package com.dueping.dto.invoice;

import com.dueping.entity.enums.ReminderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
@AllArgsConstructor
public class ReminderLogResponse {
    private Long id;
    private String channel;
    private String recipientPhone;
    private String messageContent;
    private ReminderStatus status;
    private Instant createdAt;
}
