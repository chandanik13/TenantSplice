package com.tenantsplice;

import com.tenantsplice.core.OrderPlanner;
import com.tenantsplice.core.OrderPlanner.Action;

public class PlannerChecks {

    public static void main(String[] args) {

        check("Missing live order",
                OrderPlanner.compareOrder("500", null),
                Action.INSERT);

        check("Identical orders",
                OrderPlanner.compareOrder("700", "700"),
                Action.SKIP);

        check("Modified order",
                OrderPlanner.compareOrder("900", "1200"),
                Action.CONFLICT);

        check("Missing backup order",
                OrderPlanner.compareOrder(null, null),
                Action.ABSENT);

        check("Live-only order",
                OrderPlanner.compareOrder(null, "800"),
                Action.ABSENT);

        System.out.println("All planner checks passed.");
    }

    private static void check(String testName,
                              Action actual,
                              Action expected) {

        if (actual != expected) {
            throw new AssertionError(
                    testName + " failed. Expected "
                    + expected + " but received " + actual);
        }

        System.out.println(testName + " PASSED");
    }
}