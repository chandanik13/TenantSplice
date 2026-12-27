package com.tenantsplice.core;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class PlanReview {

    public enum Result {
        APPROVED,
        SELF_APPROVAL,
        WRONG_REVIEWER,
        EXPIRED,
        ALREADY_APPROVED,
        TOO_EARLY
    }

    private final RecoveryPlan plan;

    private final UUID requesterId;

    private final UUID reviewerId;

    private Instant approvedAt;

    public PlanReview(
            RecoveryPlan plan,
            UUID requesterId,
            UUID reviewerId) {

        this.plan = Objects.requireNonNull(plan);

        this.requesterId =
                Objects.requireNonNull(requesterId);

        this.reviewerId =
                Objects.requireNonNull(reviewerId);

        if (requesterId.equals(reviewerId)) {

            throw new IllegalArgumentException(
                    "Choose a different reviewer");
        }
    }

    public synchronized Result approve(
            UUID actorId,
            Instant now) {

        Objects.requireNonNull(actorId);

        Objects.requireNonNull(now);

        if (requesterId.equals(actorId)) {
            return Result.SELF_APPROVAL;
        }

        if (!reviewerId.equals(actorId)) {
            return Result.WRONG_REVIEWER;
        }

        if (now.isBefore(plan.createdAt())) {
            return Result.TOO_EARLY;
        }

        if (plan.isExpired(now)) {
            return Result.EXPIRED;
        }

        if (approvedAt != null) {
            return Result.ALREADY_APPROVED;
        }

        approvedAt = now;

        return Result.APPROVED;
    }

    public synchronized boolean isApprovalValid(
            Instant now) {

        return approvedAt != null
                && !now.isBefore(approvedAt)
                && !plan.isExpired(now);
    }
}