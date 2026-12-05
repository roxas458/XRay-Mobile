package org.openxray;

/** Main-thread lifecycle gates for the game touch overlay. */
final class LifecyclePolicy {
    boolean prepared;
    boolean resumed;
    boolean focused;
    boolean nativeResumed;
    boolean destroyed;
    boolean failed;

    boolean canInput() {
        return prepared && resumed && focused && nativeResumed && !destroyed && !failed;
    }
}
