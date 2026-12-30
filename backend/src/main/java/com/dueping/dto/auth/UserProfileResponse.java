package com.dueping.dto.auth;

import com.dueping.entity.enums.PlanCode;
import com.dueping.entity.enums.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class UserProfileResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private UserRole role;
    private Long businessId;
    private String businessName;
    private String currency;
    private String currencySymbol;
    private String invoicePrefix;
    private PlanCode planCode;
    private String planName;
}
