package com.ecommerce.checkout.repository;

import com.ecommerce.checkout.model.Subscription;
import com.ecommerce.checkout.model.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, String> {

    List<Subscription> findByUserId(String userId);

    Optional<Subscription> findByUserIdAndStatus(String userId, SubscriptionStatus status);

    @Query("SELECT s FROM Subscription s WHERE s.status IN ('ACTIVE', 'TRIALING') AND s.nextBillingDate <= :date")
    List<Subscription> findSubscriptionsDueForBilling(@Param("date") LocalDate date);

    @Query("SELECT s FROM Subscription s WHERE s.status = 'PAST_DUE' AND s.failedPaymentAttempts >= :maxAttempts")
    List<Subscription> findSubscriptionsToCancel(@Param("maxAttempts") int maxAttempts);

    @Query("SELECT s FROM Subscription s WHERE s.status = 'TRIALING' AND s.trialEndDate <= :date")
    List<Subscription> findExpiredTrials(@Param("date") LocalDate date);

    @Query("SELECT COUNT(s) FROM Subscription s WHERE s.status IN ('ACTIVE', 'TRIALING')")
    long countActiveSubscriptions();
}
