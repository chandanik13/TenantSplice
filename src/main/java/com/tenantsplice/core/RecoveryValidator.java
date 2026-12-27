package com.tenantsplice.core;

public final class RecoveryValidator {

    private RecoveryValidator() {
    }

    // Possible validation results

    public enum ValidationStatus {

        READY_FOR_REVIEW,

        ALREADY_PRESENT
    }

    // Custom exception

    public static class RecoveryValidationException
            extends RuntimeException {

        public RecoveryValidationException(String message) {
            super(message);
        }
    }

    // Validate complete recovery summary

    public static ValidationStatus validate(
            RecoverySummary summary) {

        // Check null summary

        if (summary == null) {

            throw new RecoveryValidationException(
                    "Recovery summary cannot be null");
        }

        // Check empty recovery plan

        if (summary.totalOrders() == 0) {

            throw new RecoveryValidationException(
                    "Recovery plan cannot be empty");
        }

        // Check conflicting orders

        if (summary.conflictCount() > 0) {

            throw new RecoveryValidationException(
                    "Recovery blocked: conflicting orders found");
        }

        // Check missing backup orders

        if (summary.absentCount() > 0) {

            throw new RecoveryValidationException(
                    "Recovery blocked: orders absent from backup");
        }

        // Check whether recovery is required

        if (summary.insertCount() == 0) {

            return ValidationStatus.ALREADY_PRESENT;
        }

        // Eligible for further review

        return ValidationStatus.READY_FOR_REVIEW;
    }
}