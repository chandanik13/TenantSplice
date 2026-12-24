package com.tenantsplice;

import java.util.UUID;

import com.tenantsplice.cli.PlanCommand;

public class CommandChecks {

    // Common valid command
    static final String BASE =
            "plan --target demo "
            + "--tenant aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa "
            + "--incident INC-42 "
            + "--backup bk-" + "1".repeat(32);

    // Check whether invalid commands are rejected
    static void reject(String line) {

        try {

            PlanCommand.parse(line.split(" "));

        } catch (IllegalArgumentException expected) {

            return;
        }

        throw new AssertionError(
                "Invalid request accepted"
        );
    }

    public static void main(String[] args) {

        // Create two sample order IDs
        String first =
                " --order-id " + new UUID(0, 1);

        String second =
                " --order-id " + new UUID(0, 2);

        // Add a duplicate order ID
        String valid = BASE + second + first + first;

        var scope = PlanCommand.parse(
                valid.split(" ")
        );

        // Check duplicate removal and sorting
        if (scope.orderIds().size() != 2
                || !scope.orderIds().getFirst()
                .equals(new UUID(0, 1))) {

            throw new AssertionError(
                    "Expected sorted, distinct IDs"
            );
        }

        System.out.println("Valid command passed");

        // Test invalid commands
        reject(BASE);

        reject(valid + " --target demo");

        reject(valid + " --unknown demo");

        reject(valid + " --order-id");

        reject(valid + " --order-id 1-1-1-1-1");

        reject(valid.replace("INC-42", "!"));

        reject(valid.replace("bk-", "xx-"));

        reject(valid.replace("demo", "prod"));

        reject(valid.replace("aaaaaaaa", "zzzzzzzz"));

        System.out.println("Invalid command checks passed");

        // Create 100 order IDs
        StringBuilder many = new StringBuilder(BASE);

        for (int i = 1; i <= 100; i++) {

            many.append(" --order-id ")
                    .append(new UUID(0, i));
        }

        // Verify that 100 orders are accepted
        if (PlanCommand.parse(
                many.toString().split(" ")
        ).orderIds().size() != 100) {

            throw new AssertionError(
                    "100 IDs should pass"
            );
        }

        // Verify that 101 orders are rejected
        reject(many + " --order-id " + new UUID(0, 101));

        System.out.println("Order limit checks passed");

        System.out.println("All command checks passed");
    }
}