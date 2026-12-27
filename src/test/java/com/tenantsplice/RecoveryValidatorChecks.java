package com.tenantsplice;

import java.util.List;
import java.util.UUID;

import com.tenantsplice.core.RecoverySummary;
import com.tenantsplice.core.RecoveryValidator;
import com.tenantsplice.core.RecoveryValidator.RecoveryValidationException;
import com.tenantsplice.core.RecoveryValidator.ValidationStatus;
import com.tenantsplice.domain.RecoveryModel.Action;
import com.tenantsplice.domain.RecoveryModel.Step;

public class RecoveryValidatorChecks {

    public static void main(String[] args) {

        // Test 1: Valid recovery plan

        RecoverySummary validSummary =
                new RecoverySummary(5, 3, 2, 0, 0);

        ValidationStatus result =
                RecoveryValidator.validate(validSummary);

        if (result != ValidationStatus.READY_FOR_REVIEW) {

            throw new AssertionError(
                    "Valid recovery plan failed");
        }

        System.out.println("Valid recovery plan PASSED");

        // Test 2: All orders already present

        RecoverySummary existingSummary =
                new RecoverySummary(5, 0, 5, 0, 0);

        result = RecoveryValidator.validate(existingSummary);

        if (result != ValidationStatus.ALREADY_PRESENT) {

            throw new AssertionError(
                    "Already present check failed");
        }

        System.out.println("Already present check PASSED");

        // Test 3: Empty recovery plan

        expectBlocked(
                "Empty plan",
                new RecoverySummary(0, 0, 0, 0, 0),
                "Recovery plan cannot be empty");

        // Test 4: Conflicting orders

        expectBlocked(
                "Conflicting orders",
                new RecoverySummary(5, 2, 2, 1, 0),
                "Recovery blocked: conflicting orders found");

        // Test 5: Orders absent from backup

        expectBlocked(
                "Absent orders",
                new RecoverySummary(5, 2, 2, 0, 1),
                "Recovery blocked: orders absent from backup");

        // Test 6: Null summary

        expectBlocked(
                "Null summary",
                null,
                "Recovery summary cannot be null");

        // Test 7: Conflict without inserts

        expectBlocked(
                "Conflict without inserts",
                new RecoverySummary(5, 0, 3, 2, 0),
                "Recovery blocked: conflicting orders found");

        // Test 8: Integration with summary generation

        List<Step> steps = List.of(

                new Step(UUID.randomUUID(), Action.INSERT),

                new Step(UUID.randomUUID(), Action.SKIP),

                new Step(UUID.randomUUID(), Action.INSERT)
        );

        RecoverySummary generatedSummary =
                RecoverySummary.generate(steps);

        ValidationStatus generatedResult =
                RecoveryValidator.validate(generatedSummary);

        if (generatedResult
                != ValidationStatus.READY_FOR_REVIEW) {

            throw new AssertionError(
                    "Summary integration failed");
        }

        System.out.println(
                "Summary integration PASSED");

        System.out.println(
                "All recovery validator checks passed.");
    }

    private static void expectBlocked(
            String testName,
            RecoverySummary summary,
            String expectedMessage) {

        try {

            RecoveryValidator.validate(summary);

            throw new AssertionError(
                    testName + " was incorrectly accepted");

        } catch (RecoveryValidationException e) {

            if (!expectedMessage.equals(e.getMessage())) {

                throw new AssertionError(
                        testName + " returned wrong error", e);
            }

            System.out.println(
                    testName + " blocked successfully");
        }
    }
}