package com.ecommerce.checkout.dto;

import com.ecommerce.checkout.model.BillingPeriod;
import com.ecommerce.checkout.model.SubscriptionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionResponse {
    private String id;
    private String userId;
    private String planId;
    private String planName;
    private SubscriptionStatus status;
    private BillingPeriod billingPeriod;
    private BigDecimal amount;
    private String currency;
    private LocalDate startDate;
    private LocalDate trialEndDate;
    private LocalDate nextBillingDate;
    private LocalDateTime createdAt;
}
