package app.msime.android;

import java.util.Map;

/**
 * 百度输入法 26 键 Z–M 的下滑快捷：字母正下方居中的小字标注，下滑松手执行。
 * 全选/剪切/复制/粘贴走编辑器上下文菜单动作，段首/段尾移光标到段落（行）首尾，
 * 窗格打开键盘窗口调整（百度「窗格」是键盘窗口菜单，水杉对应键盘调整遮罩）。
 */
public final class BaiduSwipeShortcuts {
    public enum Action { SELECT_ALL, CUT, COPY, PASTE, WINDOW, PARAGRAPH_START, PARAGRAPH_END }

    private static final Map<String, Action> ACTIONS = Map.of(
        "z", Action.SELECT_ALL, "x", Action.CUT, "c", Action.COPY, "v", Action.PASTE,
        "b", Action.WINDOW, "n", Action.PARAGRAPH_START, "m", Action.PARAGRAPH_END);
    private static final Map<Action, String> LABELS = Map.of(
        Action.SELECT_ALL, "全选", Action.CUT, "剪切", Action.COPY, "复制", Action.PASTE, "粘贴",
        Action.WINDOW, "窗格", Action.PARAGRAPH_START, "段首", Action.PARAGRAPH_END, "段尾");

    private BaiduSwipeShortcuts() { }

    /** 这个字母键的下滑动作；不是 Z–M 时返回 null。 */
    public static Action action(String letter) {
        if (letter == null || letter.length() != 1) return null;
        return ACTIONS.get(TextPolicy.lowercase(letter));
    }

    /** 字母正下方小字与滑动气泡的标注；没有下滑快捷时返回空串。 */
    public static String label(String letter) {
        Action action = action(letter);
        return action == null ? "" : LABELS.get(action);
    }

    /**
     * 百度布局此刻是否生效：标准 26 键、全拼或英文模式、没有本地模式。
     * 双拼/五笔等方案的键下方是方案提示，下滑仍是原来的字母选项，不套百度快捷。
     */
    public static boolean active(boolean dedicatedEnglish, int scheme, int touchLayout, String localMode) {
        return touchLayout == KeyboardLayout.STANDARD_TOUCH_LAYOUT && "none".equals(localMode)
            && (dedicatedEnglish || scheme == InputSchemeTraits.QUANPIN);
    }
}
