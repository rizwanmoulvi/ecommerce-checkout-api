package com.ecommerce.checkout.service;

import com.ecommerce.checkout.dto.SubscriptionRequest;
import com.ecommerce.checkout.dto.SubscriptionResponse;
import com.ecommerce.checkout.model.*;
import com.ecommerce.checkout.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${checkout.subscription.trial-days}")
    private int trialDays;

    @Value("${checkout.subscription.grace-period-days}")
    private int gracePeriodDays;

    @Transactional
    public SubscriptionResponse createSubscription(SubscriptionRequest request) {
        LocalDate startDate = LocalDate.now();
        LocalDate trialEndDate = request.isStartTrial() ? startDate.plusDays(trialDays) : null;
        LocalDate nextBillingDate = calculateNextBillingDate(
                trialEndDate != null ? trialEndDate : startDate, 
                request.getBillingPeriod()
        );

        Subscription subscription = Subscription.builder()
                .userId(request.getUserId())
                .planId(request.getPlanId())
                .planName(request.getPlanName())
                .status(request.isStartTrial() ? SubscriptionStatus.TRIALING : SubscriptionStatus.ACTIVE)
                .billingPeriod(request.getBillingPeriod())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .paymentMethodId(request.getPaymentMethodId())
                .startDate(startDate)
                .trialEndDate(trialEndDate)
                .nextBillingDate(nextBillingDate)
                .failedPaymentAttempts(0)
                .build();

        subscription = subscriptionRepository.save(subscription);
        kafkaTemplate.send("subscription-events", subscription.getId(), subscription);
        
        log.info("Created subscription {} for user {}", subscription.getId(), request.getUserId());

        return toResponse(subscription);
    }

    @Transactional
    public void cancelSubscription(String subscriptionId) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new RuntimeException("Subscription not found"));
        
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        subscription.setCancelledAt(LocalDate.now());
        subscription.setEndDate(subscription.getNextBillingDate());
        subscriptionRepository.save(subscription);
        
        kafkaTemplate.send("subscription-events", subscriptionId, subscription);
        log.info("Cancelled subscription {}", subscriptionId);
    }

    public List<Subscription> getUserSubscriptions(String userId) {
        return subscriptionRepository.findByUserId(userId);
    }

    @Scheduled(cron = "0 0 2 * * *") // Run at 2 AM daily
    @Transactional
    public void processSubscriptionBilling() {
        log.info("Processing subscription billing");
        
        List<Subscription> dueSubscriptions = subscriptionRepository
                .findSubscriptionsDueForBilling(LocalDate.now());
        
        for (Subscription subscription : dueSubscriptions) {
            try {
                // Process billing via payment gateway
                boolean success = processBilling(subscription);
                
                if (success) {
                    subscription.setNextBillingDate(
                            calculateNextBillingDate(LocalDate.now(), subscription.getBillingPeriod())
                    );
                    subscription.setFailedPaymentAttempts(0);
                    subscriptionRepository.save(subscription);
                } else {
                    handleFailedBilling(subscription);
                }
            } catch (Exception e) {
                log.error("Error processing billing for subscription {}: {}", 
                        subscription.getId(), e.getMessage());
            }
        }
    }

    @Scheduled(cron = "0 30 2 * * *") // Run at 2:30 AM daily
    @Transactional
    public void processExpiredTrials() {
        log.info("Processing expired trials");
        
        List<Subscription> expiredTrials = subscriptionRepository
                .findExpiredTrials(LocalDate.now());
        
        for (Subscription subscription : expiredTrials) {
            subscription.setStatus(SubscriptionStatus.ACTIVE);
            subscriptionRepository.save(subscription);
            kafkaTemplate.send("subscription-events", subscription.getId(), subscription);
        }
    }

    private boolean processBilling(Subscription subscription) {
        // Simulate payment processing - in real scenario, call payment gateway
        return Math.random() > 0.05; // 95% success rate
    }

    private void handleFailedBilling(Subscription subscription) {
        subscription.setFailedPaymentAttempts(subscription.getFailedPaymentAttempts() + 1);
        
        if (subscription.getFailedPaymentAttempts() >= 3) {
            subscription.setStatus(SubscriptionStatus.UNPAID);
        } else {
            subscription.setStatus(SubscriptionStatus.PAST_DUE);
        }
        
        subscriptionRepository.save(subscription);
        kafkaTemplate.send("subscription-events", subscription.getId(), subscription);
    }

    private LocalDate calculateNextBillingDate(LocalDate from, BillingPeriod period) {
        return switch (period) {
            case DAILY -> from.plusDays(1);
            case WEEKLY -> from.plusWeeks(1);
            case MONTHLY -> from.plusMonths(1);
            case QUARTERLY -> from.plusMonths(3);
            case YEARLY -> from.plusYears(1);
        };
    }

    private SubscriptionResponse toResponse(Subscription subscription) {
        return SubscriptionResponse.builder()
                .id(subscription.getId())
                .userId(subscription.getUserId())
                .planId(subscription.getPlanId())
                .planName(subscription.getPlanName())
                .status(subscription.getStatus())
                .billingPeriod(subscription.getBillingPeriod())
                .amount(subscription.getAmount())
                .currency(subscription.getCurrency())
                .startDate(subscription.getStartDate())
                .trialEndDate(subscription.getTrialEndDate())
                .nextBillingDate(subscription.getNextBillingDate())
                .createdAt(subscription.getCreatedAt())
                .build();
    }
}
