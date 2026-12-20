package dev.powershortcut;

// Run with java -ea after compiling alongside PowerGesture and PowerKeyEvent.
public class PowerGestureTest {
    private static PowerKeyEvent key(boolean down, long time, long start, boolean canceled) {
        return PowerKeyEvent.parse("overrideInterceptKeyBeforeQueueing: action=ACTION_"
                + (down ? "DOWN" : "UP") + ", keyCode=KEYCODE_POWER, repeatCount=0, eventTime="
                + time + ", downTime=" + start + ", deviceId=1, screenOn = true, canceled = "
                + canceled, time, 0);
    }

    private static boolean hold(long duration, boolean canceled) {
        PowerGesture g = new PowerGesture();
        g.record(key(true, 100, 100, false));
        PowerKeyEvent up = key(false, 100 + duration, 100, canceled);
        g.record(up);
        boolean result = g.longReleased(up, 500);
        g.record(up);
        assert !g.longReleased(up, 500);
        return result;
    }

    public static void main(String[] args) {
        assert !hold(499, false);
        assert hold(500, false);
        assert hold(1200, false);
        assert !hold(3000, false);
        assert !hold(600, true);
        PowerGesture g = new PowerGesture();
        PowerKeyEvent orphan = key(false, 800, 100, false);
        g.record(orphan);
        assert !g.longReleased(orphan, 500);
        g.record(key(true, 100, 100, false));
        g.record(key(false, 150, 100, false));
        assert g.isSingleOnAwakeScreen(100);
        assert g.record(key(true, 250, 250, false));
        assert !g.isSingleOnAwakeScreen(100);
        g.record(key(false, 300, 250, false));
        assert g.ready(250);
        g.record(key(true, 400, 400, false));
        assert !g.ready(250);
        PowerKeyEvent up = key(false, 1000, 400, false);
        g.record(up);
        assert !g.longReleased(up, 500);
    }
}
