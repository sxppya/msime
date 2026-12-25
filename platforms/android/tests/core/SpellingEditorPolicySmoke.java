import app.msime.android.InputSchemeTraits;
import app.msime.android.KeyboardLayout;
import app.msime.android.SpellingEditorPolicy;

/** 编辑开关只移除空入口行，读音、状态及非拼写方案不受影响。 */
public final class SpellingEditorPolicySmoke {
    public static void main(String[] args) {
        for (int scheme : new int[] {InputSchemeTraits.QUANPIN, InputSchemeTraits.SHUANGPIN,
                InputSchemeTraits.WUBI, InputSchemeTraits.CANTONESE}) {
            check(!SpellingEditorPolicy.reserveHeader(true, scheme, false, false, "", "", false),
                "没有可见读音时不应为编辑入口保留空行");
            check(SpellingEditorPolicy.entryVisible(true, true, "ni"),
                "可见读音仍应提供编辑入口");
            check(!SpellingEditorPolicy.entryVisible(true, true, ""),
                "空白读音不能提供编辑入口");
            check(!SpellingEditorPolicy.entryVisible(true, false, "ni"),
                "不可编辑的读音不能提供编辑入口");
            check(!SpellingEditorPolicy.reserveHeader(false, scheme, false, false, "", "", false),
                "关闭后组字中的空笔行应移除");
            check(!SpellingEditorPolicy.reserveHeader(false, scheme, false, true, "合成标题", "", false),
                "空闲品牌不应重新撑高键盘");
            check(SpellingEditorPolicy.reserveHeader(false, scheme, true, true, "", "", false),
                "候选栏拼写布局从空闲时就预留读音行");
            check(SpellingEditorPolicy.reserveHeader(false, scheme, false, false, "ni", "", false),
                "必要的拼写不能丢失");
            check(SpellingEditorPolicy.reserveHeader(false, scheme, false, true, "", "准备中", false),
                "准备和失败状态不能被隐藏");
            check(SpellingEditorPolicy.reserveHeader(false, scheme, false, false, "", "", true),
                "退出模式等动作必须可达");
        }
        // 读音行常驻只给 14/18 键（拼音条在读音行上）；九键、26 键和英文键盘（屏幕上是 26 键）不常驻。
        check(SpellingEditorPolicy.keyboardReadingRow(KeyboardLayout.FOURTEEN_KEY_LAYOUT), "14 键从空闲起预留读音行");
        check(SpellingEditorPolicy.keyboardReadingRow(KeyboardLayout.EIGHTEEN_KEY_LAYOUT), "18 键从空闲起预留读音行");
        check(!SpellingEditorPolicy.keyboardReadingRow(KeyboardLayout.QUANPIN_NINE_KEY_LAYOUT),
            "九键与 26 键一样不预留读音行");
        check(!SpellingEditorPolicy.keyboardReadingRow(KeyboardLayout.STANDARD_TOUCH_LAYOUT),
            "26 键和英文键盘不预留读音行");
        // 英文键盘：单词写在输入框里，打字时不留读音行；准备中、仅直接输入这类常驻标签照常显示。
        check(!SpellingEditorPolicy.reserveEnglishHeader(""), "英文键盘打字时不留读音行");
        check(SpellingEditorPolicy.reserveEnglishHeader("准备中"), "英文键盘的准备状态不能被隐藏");
        check(SpellingEditorPolicy.reserveHeader(false, InputSchemeTraits.JAPANESE,
            false, true, "", "", false), "日语候选行保持原布局");
        // 首次弹出、会话视图还没到时按选中方案推断：全拼空闲且拼写在输入框，第一帧就不预留读音行，
        // 与会话建好后的高度一致；推断成 -1 会先预留、再变矮，键盘上方留一截空白。
        check(!SpellingEditorPolicy.reserveHeader(true,
            InputSchemeTraits.fromEngineScheme("quanpin"), false, true, "", "", false),
            "首次弹出推断出全拼时不预留读音行");
    }

    private static void check(boolean actual, String description) {
        if (!actual) throw new AssertionError(description);
    }
}
