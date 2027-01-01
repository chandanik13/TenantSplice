package com.tenantsplice;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.tenantsplice.core.PlanReview;
import com.tenantsplice.core.PlanReview.Result;
import com.tenantsplice.core.RecoveryPlan;
import com.tenantsplice.domain.OrderItem;
import com.tenantsplice.domain.OrderKey;
import com.tenantsplice.domain.RecoveryModel.*;
import com.tenantsplice.domain.RecoveryModel.Action;
import com.tenantsplice.domain.RecoveryModel.Order;
import com.tenantsplice.domain.RecoveryModel.Scope;
import com.tenantsplice.domain.RecoveryModel.Step;

public class RecoveryPlanChecks {

    public static void main(String[] args) {

        UUID tenant = UUID.randomUUID();

        UUID id = UUID.randomUUID();

        OrderKey key = new OrderKey(tenant, id);

        Order order = new Order(
                tenant,
                id,
                "PAID",
                100_000L);

        Scope scope = new Scope(
                "demo",
                tenant,
                "bk-" + "a".repeat(32),
                List.of(id),
                "INC-42");

        Clock clock = Clock.fixed(
                Instant.parse("2026-12-27T10:00:00Z"),
                ZoneOffset.UTC);

        Map<OrderKey, Order> backup =
                Map.of(key, order);

        OrderItem item = new OrderItem(
                key,
                UUID.randomUUID(),
                2,
                50_000L);

        RecoveryPlan plan = RecoveryPlan.create(
                scope,
                backup,
                Map.of(),
                Map.of(key, List.of(item)),
                Map.of(),
                clock).orElseThrow();

        // Test 1

        check(
                plan.steps().equals(
                        List.of(new Step(id, Action.INSERT))),
                "INSERT planned");

        // Test 2

        check(
                !plan.isExpired(
                        clock.instant().plusSeconds(1799)),
                "29:59 valid");

        // Test 3

        check(
                plan.isExpired(
                        clock.instant().plusSeconds(1800)),
                "30:00 expired");

        // Test 4


        check(
                RecoveryPlan.create(
                        scope,
                        backup,
                        backup,
                        Map.of(key, List.of(item)),
                        Map.of(key, List.of(item)),
                        clock).isEmpty(),
                "Already present");

        // Test 5

        OrderItem wrong = new OrderItem(
                key,
                item.itemId(),
                1,
                99_999L);

        try {

            RecoveryPlan.create(
                    scope,
                    backup,
                    Map.of(),
                    Map.of(key, List.of(wrong)),
                    Map.of(),
                    clock);

            throw new AssertionError(
                    "Incorrect total accepted");

        } catch (IllegalArgumentException e) {

            if (!"Total mismatch".equals(e.getMessage())) {
                throw e;
            }

            System.out.println(
                    "Incorrect total blocked");
        }

        // Approval testing

        UUID requester = UUID.randomUUID();

        UUID reviewer = UUID.randomUUID();

        PlanReview review = new PlanReview(
                plan,
                requester,
                reviewer);

        Instant start = clock.instant();

        Instant expiry = plan.expiresAt();

        // Test 6

        check(
                !review.isApprovalValid(start),
                "Initially pending");

        // Test 7

        check(
                review.approve(requester, start)
                        == Result.SELF_APPROVAL,
                "Self approval blocked");

        // Test 8

        check(
                review.approve(UUID.randomUUID(), start)
                        == Result.WRONG_REVIEWER,
                "Wrong reviewer blocked");

        // Test 9

        check(
                review.approve(
                        reviewer,
                        start.minusSeconds(1))
                        == Result.TOO_EARLY,
                "Early approval blocked");

        // Test 10

        check(
                review.approve(
                        reviewer,
                        start.plusSeconds(60))
                        == Result.APPROVED,
                "Reviewer approved");

        // Test 11

        check(
                review.approve(
                        reviewer,
                        start.plusSeconds(120))
                        == Result.ALREADY_APPROVED,
                "Duplicate approval blocked");

        // Test 12

        check(
                review.isApprovalValid(
                        expiry.minusSeconds(1)),
                "Valid at 29:59");

        // Test 13

        check(
                !review.isApprovalValid(expiry),
                "Invalid at 30:00");

        // Test 14

        check(
                review.approve(reviewer, expiry)
                        == Result.EXPIRED,
                "Expired approval blocked");

        System.out.println(
                "All 14 recovery plan checks passed.");
    }

    private static void check(
            boolean passed,
            String name) {

        if (!passed) {

            throw new AssertionError(name);
        }

        System.out.println(name);
    }
}