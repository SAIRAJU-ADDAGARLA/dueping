package com.dueping.repository;

import com.dueping.entity.SubscriptionPlan;
import com.dueping.entity.enums.PlanCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {
    Optional<SubscriptionPlan> findByCode(PlanCode code);
    List<SubscriptionPlan> findByActiveTrueOrderByMonthlyPriceAsc();
}
