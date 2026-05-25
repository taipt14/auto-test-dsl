package com.autotest.engine;

import com.autotest.model.AssertionType;
import org.springframework.stereotype.Component;

@Component
public class AssertionEngine {

    public AssertionResult verify(String actual, AssertionType type, String expected) {
        String a = actual  != null ? actual  : "";
        String e = expected != null ? expected : "";

        return switch (type) {
            case EQUALS -> {
                boolean ok = a.equals(e);
                yield new AssertionResult(ok,
                        ok ? "EQUALS check passed"
                           : String.format("Expected [%s] to EQUAL [%s]", a, e),
                        a, e, type);
            }
            case NOT_EQUALS -> {
                boolean ok = !a.equals(e);
                yield new AssertionResult(ok,
                        ok ? "NOT_EQUALS check passed"
                           : String.format("Expected [%s] to NOT EQUAL [%s]", a, e),
                        a, e, type);
            }
            case CONTAINS -> {
                boolean ok = a.contains(e);
                yield new AssertionResult(ok,
                        ok ? "CONTAINS check passed"
                           : String.format("Expected [%s] to CONTAIN [%s]", a, e),
                        a, e, type);
            }
            case STARTS_WITH -> {
                boolean ok = a.startsWith(e);
                yield new AssertionResult(ok,
                        ok ? "STARTS_WITH check passed"
                           : String.format("Expected [%s] to START_WITH [%s]", a, e),
                        a, e, type);
            }
            case ENDS_WITH -> {
                boolean ok = a.endsWith(e);
                yield new AssertionResult(ok,
                        ok ? "ENDS_WITH check passed"
                           : String.format("Expected [%s] to END_WITH [%s]", a, e),
                        a, e, type);
            }
            case GREATER_THAN -> numericCheck(a, e, type, (av, ev) -> av > ev,
                    "GREATER_THAN check passed",
                    String.format("Expected [%s] to be GREATER_THAN [%s]", a, e));
            case LESS_THAN -> numericCheck(a, e, type, (av, ev) -> av < ev,
                    "LESS_THAN check passed",
                    String.format("Expected [%s] to be LESS_THAN [%s]", a, e));
        };
    }

    private AssertionResult numericCheck(String a, String e, AssertionType type,
                                         DoubleBiPredicate predicate,
                                         String passMsg, String failMsg) {
        try {
            double av = Double.parseDouble(a);
            double ev = Double.parseDouble(e);
            boolean ok = predicate.test(av, ev);
            return new AssertionResult(ok, ok ? passMsg : failMsg, a, e, type);
        } catch (NumberFormatException ex) {
            return new AssertionResult(false,
                    String.format("%s: non-numeric values — actual=[%s], expected=[%s]", type, a, e),
                    a, e, type);
        }
    }

    @FunctionalInterface
    private interface DoubleBiPredicate {
        boolean test(double a, double b);
    }

    public record AssertionResult(boolean passed, String message, String actual, String expected, AssertionType type) {}
}
