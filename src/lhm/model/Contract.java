package lhm.model;

/**
 * Small helper that turns the OCL rules of the report into executable checks.
 * <p>
 * OCL has three kinds of rule and each one maps to one method here:
 * <ul>
 *   <li><b>pre</b>  (precondition)  - checked at the start of an operation, throws if the caller breaks it;</li>
 *   <li><b>post</b> (postcondition) - checked at the end of an operation, so a bug in the class itself is caught;</li>
 *   <li><b>inv</b>  (invariant)     - must be true whenever an operation has finished.</li>
 * </ul>
 * Keeping the three in one place means every OCL rule in the report can be traced to one readable line of code.
 */
public final class Contract {

    private Contract() {
        // utility class, never instantiated
    }

    /** OCL "pre": the caller broke a rule, so the call is rejected and the object is left unchanged. */
    public static void pre(boolean condition, String rule) {
        if (!condition) {
            throw new IllegalStateException(rule);
        }
    }

    /** OCL "post": the operation did not leave the object as promised (a defect in the class itself). */
    public static void post(boolean condition, String rule) {
        if (!condition) {
            throw new IllegalStateException("Postcondition failed: " + rule);
        }
    }

    /** OCL "inv": a rule that must hold for the whole life of the object. */
    public static void inv(boolean condition, String rule) {
        if (!condition) {
            throw new IllegalStateException("Invariant violated: " + rule);
        }
    }
}
