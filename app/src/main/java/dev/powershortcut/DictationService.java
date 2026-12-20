package dev.powershortcut;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.util.ArrayDeque;

/** One short, user-initiated lookup. Never follow arbitrary chat text or tap coordinates. */
public final class DictationService extends AccessibilityService {
    private static DictationService connected;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable probe = this::checkWindow;
    private long deadline;
    private boolean seenChat;

    @Override protected void onServiceConnected() { connected = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}
    @Override public void onInterrupt() { handler.removeCallbacks(probe); }

    @Override public void onDestroy() {
        handler.removeCallbacks(probe);
        if (connected == this) connected = null;
        super.onDestroy();
    }

    static void cancelRequest() {
        if (connected != null) connected.handler.removeCallbacks(connected.probe);
    }

    static void request(Context context) {
        DictationService service = connected;
        if (service == null) {
            Toast.makeText(context, "请先在无障碍设置中启用 ChatGPT 听写辅助", Toast.LENGTH_LONG).show();
            return;
        }
        service.seenChat = false;
        service.deadline = SystemClock.elapsedRealtime() + 5000;
        service.handler.postDelayed(service.probe, 250);
    }

    private void checkWindow() {
        if (Targets.chatMode(Targets.settings(this)) != Targets.ChatMode.DICTATION) return;
        if (SystemClock.elapsedRealtime() >= deadline) {
            if (seenChat) Toast.makeText(this, "未找到听写按钮，请手动点麦克风", Toast.LENGTH_SHORT).show();
            return;
        }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null && Targets.CHATGPT.contentEquals(String.valueOf(root.getPackageName()))) {
            seenChat = true;
            AccessibilityNodeInfo button = findButton(root);
            if (button != null) {
                if (!button.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    Toast.makeText(this, "请手动点听写按钮", Toast.LENGTH_SHORT).show();
                }
                return;
            }
        } else if (seenChat && root != null) {
            return;
        }
        handler.postDelayed(probe, 300);
    }

    private AccessibilityNodeInfo findButton(AccessibilityNodeInfo root) {
        ArrayDeque<AccessibilityNodeInfo> queue = new ArrayDeque<>();
        queue.add(root);
        Rect input = new Rect();
        AccessibilityNodeInfo button = null;
        int budget = 250;
        while (!queue.isEmpty() && budget-- > 0) {
            AccessibilityNodeInfo node = queue.removeFirst();
            if (node.isVisibleToUser() && node.isEnabled()) {
                if (node.isEditable()) {
                    if (!input.isEmpty()) return null;
                    node.getBoundsInScreen(input);
                } else if (DictationLabel.matches(node.getContentDescription())) {
                    AccessibilityNodeInfo candidate = node.isClickable() ? node : node.getParent();
                    if (candidate != null && candidate.isClickable() && candidate.isEnabled()
                            && candidate.isVisibleToUser() && !candidate.isEditable()
                            && Targets.CHATGPT.equals(String.valueOf(candidate.getPackageName()))) {
                        if (button != null && !button.equals(candidate)) return null;
                        button = candidate;
                    }
                }
            }
            for (int i = 0; i < node.getChildCount() && queue.size() < 250; i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) queue.addLast(child);
            }
        }
        if (button == null || input.isEmpty() || !queue.isEmpty()) return null;
        Rect bounds = new Rect();
        button.getBoundsInScreen(bounds);
        int margin = Math.round(64 * getResources().getDisplayMetrics().density);
        return !bounds.isEmpty() && bounds.width() <= 2 * margin && bounds.height() <= 2 * margin
                && bounds.centerY() >= input.top - margin && bounds.centerY() <= input.bottom + margin
                ? button : null;
    }
}
