package dev.powershortcut;

import java.util.Locale;

final class DictationLabel {
    static boolean matches(CharSequence description) {
        if (description == null) return false;
        return switch (description.toString().trim().toLowerCase(Locale.ROOT)) {
            case "听写", "开始听写", "语音输入", "开始语音输入", "麦克风",
                    "聽寫", "開始聽寫", "語音輸入", "麥克風",
                    "dictate", "dictation", "start dictation", "voice input", "microphone" -> true;
            default -> false;
        };
    }
}
