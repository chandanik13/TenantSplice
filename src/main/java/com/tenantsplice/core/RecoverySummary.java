package com.tenantsplice.core;

import com.tenantsplice.domain.RecoveryModel.Step;

import java.util.List;
import java.util.Objects;

public record RecoverySummary(
        int totalOrders,
        int insertCount,
        int skipCount,
        int conflictCount,
        int absentCount) {

    public RecoverySummary {

        if (totalOrders < 0
                || insertCount < 0
                || skipCount < 0
                || conflictCount < 0
                || absentCount < 0) {

            throw new IllegalArgumentException(
                    "Counts cannot be negative");
        }

        long calculatedTotal =
                (long) insertCount
                + skipCount
                + conflictCount
                + absentCount;

        if (totalOrders != calculatedTotal) {

            throw new IllegalArgumentException(
                    "Invalid recovery summary");
        }
    }

    public static RecoverySummary generate(
            List<Step> steps) {

        Objects.requireNonNull(
                steps, "Recovery steps cannot be null");

        int insertCount = 0;
        int skipCount = 0;
        int conflictCount = 0;
        int absentCount = 0;

        for (Step step : steps) {

            Objects.requireNonNull(
                    step, "Recovery step cannot be null");

            Objects.requireNonNull(
                    step.action(), "Action cannot be null");

            switch (step.action()) {

                case INSERT -> insertCount++;

                case SKIP -> skipCount++;

                case CONFLICT -> conflictCount++;

                case ABSENT -> absentCount++;
            }
        }

        return new RecoverySummary(
                steps.size(),
                insertCount,
                skipCount,
                conflictCount,
                absentCount);
    }

    public void displaySummary() {

        System.out.println("=".repeat(40));

        System.out.println("        RECOVERY PLAN SUMMARY");

        System.out.println("=".repeat(40));

        System.out.println(
                "Total Orders       : " + totalOrders);

        System.out.println(
                "Orders to Insert   : " + insertCount);

        System.out.println(
                "Orders to Skip     : " + skipCount);

        System.out.println(
                "Conflicting Orders : " + conflictCount);

        System.out.println(
                "Absent Orders      : " + absentCount);

        System.out.println("=".repeat(40));
    }
}