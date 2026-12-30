package com.dueping.repository;

import com.dueping.entity.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
    Optional<Subscription> findByBusinessId(Long businessId);
    Optional<Subscription> findByProviderOrderId(String providerOrderId);
    Optional<Subscription> findByProviderSubscriptionId(String providerSubscriptionId);
}
