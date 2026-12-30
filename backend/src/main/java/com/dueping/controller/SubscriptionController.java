package com.dueping.controller;

import com.dueping.dto.common.ApiMessageResponse;
import com.dueping.dto.subscription.CheckoutRequest;
import com.dueping.dto.subscription.CheckoutResponse;
import com.dueping.dto.subscription.SubscriptionPlanResponse;
import com.dueping.dto.subscription.SubscriptionResponse;
import com.dueping.security.SecurityUtils;
import com.dueping.service.SubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping("/current")
    public ResponseEntity<SubscriptionResponse> current() {
        return ResponseEntity.ok(subscriptionService.getCurrentSubscription(SecurityUtils.currentBusinessId()));
    }

    @GetMapping("/plans")
    public ResponseEntity<List<SubscriptionPlanResponse>> plans() {
        return ResponseEntity.ok(subscriptionService.listPlans());
    }

    @PostMapping("/checkout")
    public ResponseEntity<CheckoutResponse> checkout(@Valid @RequestBody CheckoutRequest request) {
        return ResponseEntity.ok(subscriptionService.initiateCheckout(SecurityUtils.currentBusinessId(), request));
    }

    @PostMapping("/webhook")
    public ResponseEntity<ApiMessageResponse> webhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature
    ) {
        subscriptionService.handleWebhook(payload, signature);
        return ResponseEntity.ok(new ApiMessageResponse("Webhook processed"));
    }
}
