package com.dueping.service;

import com.dueping.dto.auth.*;
import com.dueping.entity.Business;
import com.dueping.entity.PasswordResetToken;
import com.dueping.entity.RefreshToken;
import com.dueping.entity.Subscription;
import com.dueping.entity.User;
import com.dueping.entity.enums.UserRole;
import com.dueping.exception.BadRequestException;
import com.dueping.exception.ConflictException;
import com.dueping.exception.ResourceNotFoundException;
import com.dueping.exception.UnauthorizedException;
import com.dueping.repository.BusinessRepository;
import com.dueping.repository.PasswordResetTokenRepository;
import com.dueping.repository.RefreshTokenRepository;
import com.dueping.repository.UserRepository;
import com.dueping.security.JwtService;
import com.dueping.security.UserPrincipal;
import com.dueping.util.TokenHashUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final SubscriptionService subscriptionService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Value("${app.password-reset.expose-dev-token:false}")
    private boolean exposeDevResetToken;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Password and confirm password do not match");
        }
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(normalizedEmail)
                .phone(request.getPhone().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(UserRole.OWNER)
                .active(true)
                .build();
        user = userRepository.save(user);

        Business business = Business.builder()
                .ownerUser(user)
                .name(request.getBusinessName().trim())
                .ownerName(user.getFullName())
                .email(normalizedEmail)
                .phone(user.getPhone())
                .invoicePrefix("INV")
                .nextInvoiceSeq(1L)
                .currency("INR")
                .currencySymbol("₹")
                .defaultPaymentTerms("Payment due within 15 days of invoice date.")
                .invoiceFooterMessage("Thank you for your business!")
                .build();
        business = businessRepository.save(business);

        subscriptionService.assignFreePlan(business);

        return issueAuthTokens(user, business);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new UnauthorizedException("This account is inactive");
        }
        Business business = businessRepository.findByOwnerUserId(user.getId())
                .orElseThrow(() -> new UnauthorizedException("Business account not found"));

        return issueAuthTokens(user, business);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String tokenHash = TokenHashUtils.sha256Hex(request.getRefreshToken().trim());
        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (Boolean.TRUE.equals(stored.getRevoked()) || stored.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Refresh token has expired. Please sign in again.");
        }

        // Rotate refresh token
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        User user = stored.getUser();
        Business business = businessRepository.findByOwnerUserId(user.getId())
                .orElseThrow(() -> new UnauthorizedException("Business account not found"));

        return issueAuthTokens(user, business);
    }

    @Transactional
    public void logout(LogoutRequest request) {
        if (request == null || request.getRefreshToken() == null || request.getRefreshToken().isBlank()) {
            return;
        }
        String tokenHash = TokenHashUtils.sha256Hex(request.getRefreshToken().trim());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    @Transactional
    public ForgotPasswordResponse forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        String devToken = null;

        var userOpt = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            String rawToken = TokenHashUtils.generateOpaqueToken(32);
            PasswordResetToken resetToken = PasswordResetToken.builder()
                    .user(user)
                    .tokenHash(TokenHashUtils.sha256Hex(rawToken))
                    .expiresAt(Instant.now().plus(30, ChronoUnit.MINUTES))
                    .used(false)
                    .build();
            passwordResetTokenRepository.save(resetToken);
            log.info("Password reset token issued for userId={}", user.getId());
            if (exposeDevResetToken) {
                devToken = rawToken;
            }
        }

        return ForgotPasswordResponse.builder()
                .message("If an account exists with that email, a password reset link has been generated.")
                .resetToken(devToken)
                .build();
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Passwords do not match");
        }
        String tokenHash = TokenHashUtils.sha256Hex(request.getToken().trim());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset token"));

        if (Boolean.TRUE.equals(resetToken.getUsed()) || resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Invalid or expired password reset token");
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        // Revoke all existing sessions after password change
        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Business business = businessRepository.findByOwnerUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
        return toUserProfile(user, business);
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        user = userRepository.save(user);

        Business business = businessRepository.findByOwnerUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
        return toUserProfile(user, business);
    }

    private AuthResponse issueAuthTokens(User user, Business business) {
        UserPrincipal principal = new UserPrincipal(
                user.getId(),
                business.getId(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getFullName(),
                user.getRole(),
                Boolean.TRUE.equals(user.getActive())
        );
        String accessToken = jwtService.generateAccessToken(principal);
        String rawRefreshToken = TokenHashUtils.generateOpaqueToken(48);

        RefreshToken refreshEntity = RefreshToken.builder()
                .user(user)
                .tokenHash(TokenHashUtils.sha256Hex(rawRefreshToken))
                .expiresAt(Instant.now().plusMillis(jwtService.getRefreshTokenExpirationMs()))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshEntity);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(rawRefreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessTokenExpirationSeconds())
                .user(toUserProfile(user, business))
                .build();
    }

    private UserProfileResponse toUserProfile(User user, Business business) {
        Subscription sub = subscriptionService.getOrCreateSubscription(business.getId());
        return UserProfileResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .businessId(business.getId())
                .businessName(business.getName())
                .currency(business.getCurrency())
                .currencySymbol(business.getCurrencySymbol())
                .invoicePrefix(business.getInvoicePrefix())
                .planCode(sub.getPlan().getCode())
                .planName(sub.getPlan().getName())
                .build();
    }
}
