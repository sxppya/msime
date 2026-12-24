import app.msime.android.BaiduSwipeShortcuts;
import app.msime.android.ChineseSymbolFaces;
import app.msime.android.GridKeyGesturePolicy;
import app.msime.android.KeyboardActionRow;
import app.msime.android.KeyboardLayout;
import app.msime.android.LetterHintTable;
import app.msime.android.NineKeySidebarPolicy;
import app.msime.android.SwipeHintPolicy;
import app.msime.android.TouchKeyStyle;
import java.util.List;
import java.util.Map;

/** 百度布局：上滑字符表、下滑快捷、底行键序、数字键盘左栏与空格位。 */
public final class BaiduLayoutSmoke {
    public static void main(String[] args) {
        String[][] pinyin = {
            {"q", "1"}, {"w", "2"}, {"e", "3"}, {"r", "4"}, {"t", "5"},
            {"y", "6"}, {"u", "7"}, {"i", "8"}, {"o", "9"}, {"p", "0"},
            {"a", "!"}, {"s", "@"}, {"d", "#"}, {"f", "¥"}, {"g", "%"},
            {"h", "&"}, {"j", "*"}, {"k", "("}, {"l", ")"},
            {"z", "~"}, {"x", "/"}, {"c", "-"}, {"v", "_"}, {"b", ":"},
            {"n", ";"}, {"m", "?"}};
        for (String[] entry : pinyin)
            check(entry[1].equals(LetterHintTable.hint(entry[0], false, Map.of())),
                "拼音上滑 " + entry[0] + " 应为 " + entry[1]);
        check("$".equals(LetterHintTable.hint("f", true, Map.of())), "英文 F 上滑 $");
        check("'".equals(LetterHintTable.hint("z", true, Map.of())), "英文 Z 上滑 '");
        check("/".equals(LetterHintTable.hint("x", true, Map.of())), "英文 X 上滑 /");
        check("_".equals(LetterHintTable.face("v", false, false, true,
            ChineseSymbolFaces.Marks.DEFAULT, Map.of())), "V 角标画下划线不画破折号");
        check(!LetterHintTable.routesThroughEngine("_"), "下划线按字面上屏");

        check(BaiduSwipeShortcuts.action("z") == BaiduSwipeShortcuts.Action.SELECT_ALL, "Z 下滑全选");
        check(BaiduSwipeShortcuts.action("x") == BaiduSwipeShortcuts.Action.CUT, "X 下滑剪切");
        check(BaiduSwipeShortcuts.action("c") == BaiduSwipeShortcuts.Action.COPY, "C 下滑复制");
        check(BaiduSwipeShortcuts.action("v") == BaiduSwipeShortcuts.Action.PASTE, "V 下滑粘贴");
        check(BaiduSwipeShortcuts.action("b") == BaiduSwipeShortcuts.Action.WINDOW, "B 下滑窗格");
        check(BaiduSwipeShortcuts.action("n") == BaiduSwipeShortcuts.Action.PARAGRAPH_START, "N 下滑段首");
        check(BaiduSwipeShortcuts.action("m") == BaiduSwipeShortcuts.Action.PARAGRAPH_END, "M 下滑段尾");
        check(BaiduSwipeShortcuts.action("a") == null && BaiduSwipeShortcuts.label("a").isEmpty(),
            "A 无下滑快捷");
        check("全选".equals(BaiduSwipeShortcuts.label("Z")), "标注大小写不敏感");
        check(BaiduSwipeShortcuts.active(false, 0, KeyboardLayout.STANDARD_TOUCH_LAYOUT, "none"),
            "全拼标准 26 键生效");
        check(BaiduSwipeShortcuts.active(true, 1, KeyboardLayout.STANDARD_TOUCH_LAYOUT, "none"),
            "英文模式生效");
        check(!BaiduSwipeShortcuts.active(false, 1, KeyboardLayout.STANDARD_TOUCH_LAYOUT, "none"),
            "双拼不生效");
        check(!BaiduSwipeShortcuts.active(false, 0, KeyboardLayout.QUANPIN_NINE_KEY_LAYOUT, "none"),
            "九键不生效");

        // 下滑触发快捷、滑回取消、再滑出恢复；上滑仍是符号。
        GridKeyGesturePolicy.Gesture gesture =
            new GridKeyGesturePolicy.Gesture(null, true, false, true);
        gesture.start(0, 0f, 0f, SwipeHintPolicy.UP, 14f, true);
        gesture.move(0, 1, 0f, 20f);
        check(gesture.mode() == GridKeyGesturePolicy.Mode.SHORTCUT, "组字中下滑也触发快捷");
        gesture.move(0, 1, 0f, 2f);
        check(gesture.mode() == GridKeyGesturePolicy.Mode.DISARMED && gesture.disarmedShortcut(),
            "滑回取消快捷");
        gesture.move(0, 1, 0f, 20f);
        check(gesture.mode() == GridKeyGesturePolicy.Mode.SHORTCUT, "再滑出恢复快捷");
        GridKeyGesturePolicy.Gesture up =
            new GridKeyGesturePolicy.Gesture(null, true, false, true);
        up.start(0, 0f, 0f, SwipeHintPolicy.UP, 14f, false);
        up.move(0, 1, 0f, -20f);
        check(up.mode() == GridKeyGesturePolicy.Mode.SYMBOL, "上滑仍出符号");

        List<KeyboardActionRow.DesignSlot> slots = KeyboardActionRow
            .designEntries(KeyboardLayout.STANDARD_TOUCH_LAYOUT, false)
            .stream().map(KeyboardActionRow.DesignEntry::slot).toList();
        check(slots.equals(List.of(KeyboardActionRow.DesignSlot.LAYER,
                KeyboardActionRow.DesignSlot.LANGUAGE, KeyboardActionRow.DesignSlot.SYMBOL_PANEL,
                KeyboardActionRow.DesignSlot.SPACE, KeyboardActionRow.DesignSlot.PERIOD,
                KeyboardActionRow.DesignSlot.RETURN)),
            "百度底行 123|中英|符|空格|句号|回车，实际 " + slots);
        // 百度比例：空格缩到 2.625 份、回车加宽到 2.5 份；旧表情键样式映射为符号键加逗号，比例相同。
        for (TouchKeyStyle.Row style : new TouchKeyStyle.Row[] {
                TouchKeyStyle.Row.STANDARD, TouchKeyStyle.Row.EMOJI}) {
            List<KeyboardActionRow.DesignEntry> row = KeyboardActionRow.designEntries(
                KeyboardLayout.STANDARD_TOUCH_LAYOUT, false, false, false, false, style);
            float space = row.stream().filter(e -> e.slot() == KeyboardActionRow.DesignSlot.SPACE)
                .findFirst().orElseThrow().weight();
            float ret = row.stream().filter(e -> e.slot() == KeyboardActionRow.DesignSlot.RETURN)
                .findFirst().orElseThrow().weight();
            check(space == 2.625f && ret == 2.5f,
                style + " 空格 2.625、回车 2.5，实际 " + space + "/" + ret);
            check(row.stream().noneMatch(e -> e.slot() == KeyboardActionRow.DesignSlot.EMOJI),
                style + " 26 键底行不出现表情键");
        }

        check(NineKeySidebarPolicy.DEFAULT_DIGIT_SYMBOLS.subList(0, 4)
                .equals(List.of("+", "-", "×", "÷")), "数字键盘左列 +-×÷");
        check(TouchKeyStyle.NumberPadSpace.PLATFORM_DEFAULT.resolved()
                == TouchKeyStyle.NumberPadSpace.BEFORE_ZERO, "数字键盘空格默认在 0 左边");
        System.out.println("BaiduLayoutSmoke ok");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
