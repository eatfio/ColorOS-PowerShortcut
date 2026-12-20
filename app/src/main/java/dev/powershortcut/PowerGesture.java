package dev.powershortcut;

final class PowerGesture {
    static final long DEFAULT_WINDOW_MS = 300;
    private final long windowMs;
    private long previousDown = -1;
    private long releasedDown = -1;
    private int presses;
    private boolean previousDownWasScreenOn;

    PowerGesture() { this(DEFAULT_WINDOW_MS); }

    PowerGesture(long windowMs) { this.windowMs = windowMs; }

    boolean record(PowerKeyEvent event) {
        if (!event.down) {
            if (event.downTime == previousDown) releasedDown = event.canceled ? -1 : previousDown;
            return false;
        }
        long gap = event.time - previousDown;
        if (previousDown >= 0 && gap < 50) return false;
        boolean sameSequence = previousDown >= 0 && gap <= windowMs;
        boolean previousReleased = releasedDown == previousDown;
        presses = sameSequence ? presses + 1 : 1;
        previousDown = event.time;
        previousDownWasScreenOn = event.screenOn;
        if ((sameSequence && !previousReleased) || event.canceled) presses = 3;
        return presses == 2;
    }

    static final long HOLD_MS = 500;
    private long heldDown = -1;

    // Return the down time of the only press eligible for a timer, or -1 to cancel.
    long recordHold(PowerKeyEvent event) {
        if (event.down) {
            if (event.downTime <= previousDown) {
                if (event.canceled && event.downTime == heldDown) heldDown = -1;
                return heldDown;
            }
            boolean multiple = previousDown >= 0 && event.downTime - previousDown <= windowMs;
            previousDown = event.downTime;
            heldDown = event.canceled || multiple ? -1 : event.downTime;
        } else if (event.downTime == heldDown && (event.canceled || event.time - heldDown < HOLD_MS)) {
            heldDown = -1;
        }
        return heldDown;
    }

    boolean consumeHold(long down) {
        if (down < 0 || down != heldDown) return false;
        heldDown = -1;
        return true;
    }

    boolean ready(long secondDown) {
        return isDoubleCandidate(secondDown) && releasedDown == secondDown;
    }

    boolean isDoubleCandidate(long secondDown) {
        return previousDown == secondDown && presses == 2;
    }

    boolean isSingleOnAwakeScreen(long down) {
        return presses == 1 && previousDownWasScreenOn && previousDown == down && releasedDown == down;
    }
}
