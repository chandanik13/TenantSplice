package com.tenantsplice;

import com.tenantsplice.cli.PlanCommand;
import com.tenantsplice.domain.RecoveryModel.Scope;

public class Main {

    private static final String APP_NAME = "TenantSplice";

    private static final String APP_VERSION = "1.0-SNAPSHOT";

    private static final String APP_DESCRIPTION =
            "Tenant-Level Database Backup and Recovery CLI";

    // Display application information
    private static void displayBanner() {

        System.out.println("=".repeat(50));
        System.out.println(APP_NAME);
        System.out.println("Version: " + APP_VERSION);
        System.out.println(APP_DESCRIPTION);
        System.out.println("=".repeat(50));
    }

    // Display available commands
    private static void displayHelp() {

        System.out.println("\nAvailable Commands:");

        System.out.println(
                "--help       Display available commands"
        );

        System.out.println(
                "--version    Display application version"
        );

        System.out.println(
                "plan         Validate a recovery request"
        );

        System.out.println("\nRequired Plan Options:");

        System.out.println("--target     Target environment");
        System.out.println("--tenant     Tenant UUID");
        System.out.println("--backup     Backup ID");
        System.out.println("--incident   Incident ID");
        System.out.println("--order-id   Order UUID");
    }

    // Process recovery request
    private static void handlePlan(String[] args) {

        Scope scope = PlanCommand.parse(args);

        System.out.println("\nRecovery Request Validated");
        System.out.println("-".repeat(50));

        System.out.println("Target: " + scope.target());

        System.out.println("Tenant ID: " + scope.tenantId());

        System.out.println("Backup ID: " + scope.backupId());

        System.out.println("Incident ID: " + scope.incidentId());

        System.out.println(
                "Total Orders: " + scope.orderIds().size()
        );

        System.out.println("\nRequested Order IDs:");

        for (int i = 0; i < scope.orderIds().size(); i++) {

            System.out.println(
                    (i + 1) + ". " + scope.orderIds().get(i)
            );
        }

        System.out.println("-".repeat(50));

        System.out.println("Status: REQUEST VALIDATED");
    }

    // Application entry point
    public static void main(String[] args) {

        try {

            if (args.length == 0) {

                displayBanner();
                displayHelp();

                return;
            }

            String command = args[0];

            switch (command) {

                case "--help" -> displayHelp();

                case "--version" ->
                        System.out.println(
                                APP_NAME + " " + APP_VERSION
                        );

                case "plan" -> handlePlan(args);

                default -> throw new IllegalArgumentException(
                        "Unknown command. Use --help"
                );
            }

        } catch (IllegalArgumentException e) {

            System.err.println(
                    "Error: " + e.getMessage()
            );

            System.exit(2);
        }
    }
}