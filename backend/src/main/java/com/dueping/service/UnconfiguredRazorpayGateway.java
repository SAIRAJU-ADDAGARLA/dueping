package com.dueping.service;

import com.dueping.config.RazorpayProperties;
import com.dueping.dto.subscription.CheckoutResponse;
import com.dueping.entity.Business;
import com.dueping.entity.SubscriptionPlan;
import com.dueping.entity.enums.BillingPeriod;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Default Razorpay integration adapter.
 * Does NOT fabricate successful payments or activate paid plans without verified provider credentials.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UnconfiguredRazorpayGateway implements RazorpayGateway {

    private final RazorpayProperties properties;

    @Override
    public boolean isConfigured() {
        return properties.isEnabled()
                && properties.getKeyId() != null && !properties.getKeyId().isBlank()
                && properties.getKeySecret() != null && !properties.getKeySecret().isBlank();
    }

    @Override
    public CheckoutResponse createCheckoutOrder(Business business, SubscriptionPlan plan, BillingPeriod billingPeriod) {
        if (!isConfigured()) {
            return CheckoutResponse.builder()
                    .gatewayConfigured(false)
                    .provider("RAZORPAY")
                    .status("GATEWAY_NOT_CONFIGURED")
                    .planCode(plan.getCode().name())
                    .amount(plan.getMonthlyPrice())
                    .currency(plan.getCurrency())
                    .message("Online billing via Razorpay is not yet configured on this server. "
                            + "Set RAZORPAY_ENABLED=true along with RAZORPAY_KEY_ID, RAZORPAY_KEY_SECRET, "
                            + "and RAZORPAY_WEBHOOK_SECRET to accept live subscription payments. "
                            + "Your current plan remains unchanged.")
                    .build();
        }
        // When credentials are provisioned, wire the official Razorpay Java SDK order creation here.
        log.info("Razorpay order creation requested for business={} plan={} period={}",
                business.getId(), plan.getCode(), billingPeriod);
        return CheckoutResponse.builder()
                .gatewayConfigured(true)
                .provider("RAZORPAY")
                .status("PENDING_PROVIDER_SDK")
                .planCode(plan.getCode().name())
                .amount(plan.getMonthlyPrice())
                .currency(plan.getCurrency())
                .publicKey(properties.getKeyId())
                .message("Razorpay credentials detected. Complete order creation with the Razorpay Orders API "
                        + "before activating the subscription.")
                .build();
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signatureHeader) {
        String secret = properties.getWebhookSecret();
        if (secret == null || secret.isBlank() || signatureHeader == null || signatureHeader.isBlank()) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] computed = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String expectedHex = HexFormat.of().formatHex(computed);
            return MessageDigest.isEqual(
                    expectedHex.getBytes(StandardCharsets.UTF_8),
                    signatureHeader.trim().getBytes(StandardCharsets.UTF_8)
            );
        } catch (Exception ex) {
            log.warn("Failed to verify Razorpay webhook signature: {}", ex.getMessage());
            return false;
        }
    }
}
