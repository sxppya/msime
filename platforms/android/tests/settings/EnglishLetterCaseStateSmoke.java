import app.msime.android.EnglishLetterCaseState;

public final class EnglishLetterCaseStateSmoke {
    static void check(boolean condition) { if (!condition) throw new AssertionError(); }

    public static void main(String[] args) {
        EnglishLetterCaseState state = new EnglishLetterCaseState();
        check(state.mode() == EnglishLetterCaseState.Mode.LOWERCASE);
        check(state.accessibilityLabel(false).equals("切换到英文大写"));
        check(state.accessibilityValue().equals("关闭"));

        // 点一次 Shift 直接进大写锁定，字母用不掉，再点一次取消。
        state.toggle();
        check(state.mode() == EnglishLetterCaseState.Mode.CAPS_LOCK);
        check(state.keyText().equals("⇪"));
        check(state.accessibilityLabel(true).equals("大写锁定"));
        check(state.accessibilityValue().equals("开启"));
        check(!state.consumeLetter());
        check(!state.applyAutomatic(false));
        check(state.mode() == EnglishLetterCaseState.Mode.CAPS_LOCK);
        state.toggle();
        check(state.mode() == EnglishLetterCaseState.Mode.LOWERCASE);
        check(state.keyText().equals("⇧"));

        // 句首自动大写仍是一次性：一个字母用掉；自动状态下点 Shift 升级为锁定。
        check(state.applyAutomatic(true));
        check(state.isAutomatic());
        check(!state.isPressedShift());
        check(state.accessibilityValue().equals("自动开启"));
        check(state.consumeLetter());
        check(state.mode() == EnglishLetterCaseState.Mode.LOWERCASE);
        check(!state.isAutomatic());
        state.applyAutomatic(true);
        state.toggle();
        check(state.mode() == EnglishLetterCaseState.Mode.CAPS_LOCK);
        check(!state.isAutomatic());
        state.toggle();
        check(state.mode() == EnglishLetterCaseState.Mode.LOWERCASE);

        // 组字中臂辅助码是一次性：武装、字母用掉、再点取消，都不进锁定。
        state.toggleOneShot();
        check(state.mode() == EnglishLetterCaseState.Mode.SHIFTED);
        check(state.isPressedShift());
        check(state.accessibilityValue().equals("下一字母"));
        check(state.consumeLetter());
        check(state.mode() == EnglishLetterCaseState.Mode.LOWERCASE);
        state.toggleOneShot();
        state.toggleOneShot();
        check(state.mode() == EnglishLetterCaseState.Mode.LOWERCASE);

        state.toggle();
        state.reset();
        check(state.mode() == EnglishLetterCaseState.Mode.LOWERCASE);
        System.out.println("Android English letter case: single-tap Caps Lock, automatic and helpcode one-shot passed");
    }
}
