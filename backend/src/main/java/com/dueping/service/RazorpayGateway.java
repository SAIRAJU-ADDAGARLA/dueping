package com.dueping.service;

import com.dueping.dto.subscription.CheckoutResponse;
import com.dueping.entity.Business;
import com.dueping.entity.SubscriptionPlan;
import com.dueping.entity.enums.BillingPeriod;

public interface RazorpayGateway {

    boolean isConfigured();

    CheckoutResponse createCheckoutOrder(Business business, SubscriptionPlan plan, BillingPeriod billingPeriod);

    boolean verifyWebhookSignature(String payload, String signatureHeader);
}
