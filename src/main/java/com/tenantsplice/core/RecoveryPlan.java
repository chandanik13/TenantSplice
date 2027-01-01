package com.tenantsplice.core;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.Action;
import com.tenantsplice.domain.RecoveryModel.Order;
import com.tenantsplice.domain.RecoveryModel.Scope;
import com.tenantsplice.domain.RecoveryModel.Step;

public final class RecoveryPlan {

    private static final Duration VALIDITY =
            Duration.ofMinutes(30);

    private final UUID planId;
    private final Scope scope;
    private final Instant createdAt;
    private final Instant expiresAt;
    private final List<Step> steps;

    private RecoveryPlan(
            Scope scope,
            List<Step> steps,
            Instant now) {

        this.planId = UUID.randomUUID();

        this.scope = scope;

        this.createdAt = now;

        this.expiresAt = now.plus(VALIDITY);

        this.steps = List.copyOf(steps);
    }

    public static Optional<RecoveryPlan> create(
            Scope scope,
            Map<OrderKey, Order> backup,
            Map<OrderKey, Order> live,
            Map<OrderKey, List<OrderItem>> backupItems,
            Map<OrderKey, List<OrderItem>> liveItems,
            Clock clock) 
            {

        List<Step> steps = OrderPlanner.plan(
                    scope,
                    backup,
                    live,
                    backupItems,
                    liveItems
            );

        RecoverySummary summary =
                RecoverySummary.generate(steps);

        var status =
                RecoveryValidator.validate(summary);

        if (status ==
                RecoveryValidator.ValidationStatus.ALREADY_PRESENT) {

            return Optional.empty();
        }

        for (Step step : steps) {

            if (step.action() == Action.INSERT) {

                OrderKey key = new OrderKey(
                        scope.tenantId(),
                        step.orderId());

                List<OrderItem> items =
                        backupItems.getOrDefault(
                                key, List.of());

                OrderBalanceValidator.validate(
                        backup.get(key), items);
            }
        }

        return Optional.of(
                new RecoveryPlan(
                        scope,
                        steps,
                        clock.instant()));
    }

    public boolean isExpired(Instant now) {

        return !now.isBefore(expiresAt);
    }

    public UUID planId() {
        return planId;
    }

    public Scope scope() {
        return scope;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public List<Step> steps() {
        return steps;
    }
}