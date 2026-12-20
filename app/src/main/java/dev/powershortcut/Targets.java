package dev.powershortcut;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Toast;

final class Targets {
    static final String LONG_PRESS = "long_press";
    static final String CHAT_MODE = "chatgpt_launch_mode";
    enum ChatMode { NORMAL, DICTATION, VOICE }

    static ChatMode chatMode(SharedPreferences prefs) {
        String mode = prefs.getString(CHAT_MODE, null);
        if (mode == null && prefs.getBoolean("chatgpt_dictation", false)) return ChatMode.DICTATION;
        if (ChatMode.DICTATION.name().equals(mode)) return ChatMode.DICTATION;
        if (ChatMode.VOICE.name().equals(mode)) return ChatMode.VOICE;
        return ChatMode.NORMAL;
    }
    static final String CHATGPT = "com.openai.chatgpt";
    static final String CHATGPT_SLEEP = "chatgpt_defer_sleep";
    static final String WALLET_SLEEP = "wallet_defer_sleep";
    static final String WALLET = "com.google.android.apps.walletnfcrel";
    static final String QUICKDRAW = "com.google.android.apps.wallet.main.QUICKDRAW";
    private static final String WALLET_PRESET = "preset:" + WALLET;

    static SharedPreferences settings(Context context) {
        return context.getSharedPreferences("shortcut", Context.MODE_PRIVATE);
    }

    static boolean open(Activity activity, String target) {
        DictationService.cancelRequest();
        ChatMode mode = ChatMode.NORMAL;
        if (isChatGpt(target)) {
            mode = chatMode(settings(activity));
            target = CHATGPT;
            if (mode == ChatMode.VOICE) {
                if (tryOpen(activity, new Intent(Intent.ACTION_VOICE_COMMAND).setPackage(CHATGPT))
                        || tryOpen(activity, new Intent(Intent.ACTION_ASSIST).setPackage(CHATGPT))) return true;
                Toast.makeText(activity, "未找到 ChatGPT 语音入口，尝试普通打开", Toast.LENGTH_SHORT).show();
            }
        }
        if (target.startsWith("preset:")) {
            String app = target.substring("preset:".length());
            if (target.equals(WALLET_PRESET)) {
                if (openWalletQuickDraw(activity)) return true;
            } else if (tryOpen(activity, new Intent(Intent.ACTION_ASSIST).setPackage(app))) {
                return true;
            }
            target = app;
        }
        Intent launcher = target.isEmpty() ? null
                : activity.getPackageManager().getLaunchIntentForPackage(target);
        if (launcher != null && tryOpen(activity, launcher)) {
            if (mode == ChatMode.DICTATION) DictationService.request(activity);
            return true;
        }
        Toast.makeText(activity, "无法打开目标，请检查应用是否已安装", Toast.LENGTH_LONG).show();
        return false;
    }

    static boolean isChatGpt(String target) {
        return CHATGPT.equals(target) || ("preset:" + CHATGPT).equals(target);
    }

    static boolean deferSleep(String target, SharedPreferences settings) {
        if (isChatGpt(target)) return settings.getBoolean(CHATGPT_SLEEP, false);
        return isWalletPreset(target) && settings.getBoolean(WALLET_SLEEP, false);
    }

    static boolean isWalletPreset(String target) {
        return WALLET_PRESET.equals(target);
    }

    static boolean openWalletQuickDraw(Activity activity) {
        return tryOpen(activity, new Intent(QUICKDRAW).setPackage(WALLET));
    }

    private static boolean tryOpen(Activity activity, Intent intent) {
        try {
            activity.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (ActivityNotFoundException | SecurityException problem) {
            return false;
        }
    }
}
