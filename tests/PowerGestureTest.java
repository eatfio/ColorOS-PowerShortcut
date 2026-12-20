package dev.powershortcut;

// Run with java -ea after compiling alongside PowerGesture, PowerKeyEvent and DictationLabel.
public class PowerGestureTest {
    private static PowerKeyEvent key(boolean down, long time, long start, boolean canceled) {
        return PowerKeyEvent.parse("overrideInterceptKeyBeforeQueueing: action=ACTION_"
                + (down ? "DOWN" : "UP") + ", keyCode=KEYCODE_POWER, repeatCount=0, eventTime="
                + time + ", downTime=" + start + ", deviceId=1, screenOn = true, canceled = "
                + canceled, time, 0);
    }

    public static void main(String[] args) {
        assert PowerGesture.HOLD_MS == 500;
        PowerGesture hold = new PowerGesture();
        assert hold.recordHold(key(true, 100, 100, false)) == 100;
        assert hold.recordHold(key(false, 599, 100, false)) == -1;
        assert !hold.consumeHold(100);
        assert hold.recordHold(key(true, 1000, 1000, false)) == 1000;
        assert hold.consumeHold(1000); // timer fires before any release
        assert !hold.consumeHold(1000);
        assert hold.recordHold(key(false, 1900, 1000, false)) == -1;
        assert hold.recordHold(key(true, 2000, 2000, false)) == 2000;
        assert hold.recordHold(key(false, 2500, 2000, false)) == 2000;
        assert hold.consumeHold(2000);
        hold.recordHold(key(true, 3000, 3000, false));
        assert hold.recordHold(key(false, 3100, 3000, true)) == -1;
        assert hold.recordHold(key(true, 3200, 3200, false)) == -1;
        assert !hold.consumeHold(3200);
        assert DictationLabel.matches("听写");
        assert DictationLabel.matches("Dictate");
        assert !DictationLabel.matches(null);
        assert !DictationLabel.matches("发送");
        assert !DictationLabel.matches("Start voice mode");
        assert !DictationLabel.matches("语音对话");
        PowerGesture g = new PowerGesture();
        g.record(key(true, 100, 100, false));
        g.record(key(false, 150, 100, false));
        assert g.isSingleOnAwakeScreen(100);
        assert g.record(key(true, 250, 250, false));
        assert !g.isSingleOnAwakeScreen(100);
        g.record(key(false, 300, 250, false));
        assert g.ready(250);
        g.record(key(true, 400, 400, false));
        assert !g.ready(250);
    }
}
