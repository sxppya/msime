import app.msime.android.LetterHintTable;

public final class LetterHintTableSmoke {
    public static void main(String[] args) {
        // 百度上滑字符表：拼音 q1…p0 / a!s@d#f¥g%h&j*k(l) / z~x/c-v_b:n;m?
        String rows = "q1w2e3r4t5y6u7i8o9p0a!s@d#f\u00a5g%h&j*k(l)z~x/c-v_b:n;m?";
        int count = 0;
        for (int index = 0; index < rows.length(); index += 2) {
            String letter = rows.substring(index, index + 1);
            String hint = rows.substring(index + 1, index + 2);
            check(hint.equals(LetterHintTable.hint(letter)), "hint of " + letter);
            check(hint.equals(LetterHintTable.hint(letter.toUpperCase(java.util.Locale.ROOT))),
                "uppercase " + letter + " reads the same hint");
            count++;
        }
        check(count == 26, "all 26 letters carry a hint");
        check(LetterHintTable.hint("1") == null && LetterHintTable.hint("") == null
            && LetterHintTable.hint(null) == null && LetterHintTable.hint("ab") == null,
            "non-letters have no hint");
        check(!LetterHintTable.hasHint("\uff0c") && LetterHintTable.hasHint("m"), "hasHint");

        // 英文只换 F/Z：f$、z'。
        check("$".equals(LetterHintTable.hint("f", true)), "english f hint");
        check("'".equals(LetterHintTable.hint("z", true)), "english z hint");
        check("\u00a5".equals(LetterHintTable.hint("f", false)), "pinyin f hint");
        check("~".equals(LetterHintTable.hint("z", false)), "pinyin z hint");

        // 中文标点转写 ! ( ) : ; ?，键面画全角并走 Engine；V 的下划线原样。
        java.util.Map<String, String> chinese = java.util.Map.of(
            "a", "\uff01", "k", "\uff08", "l", "\uff09", "b", "\uff1a",
            "n", "\uff1b", "m", "\uff1f");
        for (int index = 0; index < rows.length(); index += 2) {
            String letter = rows.substring(index, index + 1);
            String hint = rows.substring(index + 1, index + 2);
            check(hint.equals(LetterHintTable.face(letter, false)), "halfwidth face: " + letter);
            check(chinese.getOrDefault(letter, hint).equals(LetterHintTable.face(letter, true)),
                "Chinese face of " + letter);
            check(LetterHintTable.routesThroughEngine(hint) == chinese.containsKey(letter),
                "Engine route of " + letter);
        }
        check("_".equals(LetterHintTable.face("v", true)) && !LetterHintTable.routesThroughEngine("_"),
            "underscore stays literal");
        check(LetterHintTable.face("1", true) == null && LetterHintTable.face(null, false) == null,
            "non-letters have no face");
        check(!LetterHintTable.routesThroughEngine(null) && !LetterHintTable.routesThroughEngine("")
            && !LetterHintTable.routesThroughEngine("\uff1f"), "only single ASCII marks route through the Engine");
        // 日语方案的角标键面与上屏走同一张日文表。
        check("\uff08".equals(LetterHintTable.face("k", false, true, true,
            app.msime.android.ChineseSymbolFaces.Marks.DEFAULT)), "Japanese k hint uses bracket face");
        check("\u30fb".equals(LetterHintTable.face("x", false, true, true,
            app.msime.android.ChineseSymbolFaces.Marks.DEFAULT)), "Japanese x hint is the middle dot");
        check(LetterHintTable.routesThroughEngine("(", true)
                && !LetterHintTable.routesThroughEngine("@", true), "Japanese routes mapped marks through the Engine");
        System.out.println("Android letter hints: Baidu swipe table passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
