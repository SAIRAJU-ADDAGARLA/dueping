package com.dueping.security;

import com.dueping.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static UserPrincipal currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new UnauthorizedException("Authentication required");
        }
        return principal;
    }

    public static Long currentUserId() {
        return currentUser().getUserId();
    }

    public static Long currentBusinessId() {
        Long businessId = currentUser().getBusinessId();
        if (businessId == null) {
            throw new UnauthorizedException("No business associated with this account");
        }
        return businessId;
    }
}
