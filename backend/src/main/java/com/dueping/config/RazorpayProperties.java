package com.dueping.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.razorpay")
public class RazorpayProperties {
    private boolean enabled = false;
    private String keyId = "";
    private String keySecret = "";
    private String webhookSecret = "";
}
