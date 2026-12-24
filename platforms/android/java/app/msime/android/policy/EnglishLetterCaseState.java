package app.msime.android;

/**
 * Shift 大小写状态，不依赖 Android：手动点按 Shift 一次进入大写锁定、再点一次取消；
 * 句首自动大写仍是一次性的 {@link Mode#SHIFTED}，输入一个字母后回到小写。
 * 中文组字中 Shift 臂辅助码也是一次性的，走 {@link #toggleOneShot}，不进入锁定。
 */
public final class EnglishLetterCaseState {
    public enum Mode { LOWERCASE, SHIFTED, CAPS_LOCK }

    private Mode mode = Mode.LOWERCASE;
    private boolean automatic;

    public Mode mode() { return mode; }
    public boolean usesUppercase() { return mode != Mode.LOWERCASE; }
    public boolean isAutomatic() { return automatic; }

    public void reset() {
        mode = Mode.LOWERCASE;
        automatic = false;
    }

    /** 手动点一次 Shift：不在锁定时进入大写锁定（自动大写的一次性状态也升级为锁定），锁定时回到小写。 */
    public void toggle() {
        automatic = false;
        mode = mode == Mode.CAPS_LOCK ? Mode.LOWERCASE : Mode.CAPS_LOCK;
    }

    /**
     * 中文组字中点 Shift 臂辅助码：只武装下一个字母，不锁定，免得后续字母一直当辅助码、
     * 组字续不上拼音。再点一次取消武装；万一已在锁定（组字中本不该出现）也回到小写。
     */
    public void toggleOneShot() {
        automatic = false;
        mode = mode == Mode.LOWERCASE ? Mode.SHIFTED : Mode.LOWERCASE;
    }

    /** 编辑器回报光标位置时重算句首自动大写；锁定状态不受影响。 */
    public boolean applyAutomatic(boolean shouldShift) {
        if (mode == Mode.CAPS_LOCK) return false;
        Mode previous = mode;
        mode = shouldShift ? Mode.SHIFTED : Mode.LOWERCASE;
        automatic = shouldShift;
        return previous != mode;
    }

    /** 用户手动武装、还没被字母用掉的一次性大写（辅助码）；自动大写不算。 */
    public boolean isPressedShift() { return mode == Mode.SHIFTED && !automatic; }

    public boolean consumeLetter() {
        if (mode != Mode.SHIFTED) return false;
        mode = Mode.LOWERCASE;
        automatic = false;
        return true;
    }

    public String keyText() {
        return mode == Mode.CAPS_LOCK ? "⇪" : "⇧";
    }

    public String accessibilityLabel(boolean englishMode) {
        return switch (mode) {
            case LOWERCASE -> englishMode ? "大写" : "切换到英文大写";
            case SHIFTED -> "大写";
            case CAPS_LOCK -> "大写锁定";
        };
    }

    public String accessibilityValue() {
        return switch (mode) {
            case LOWERCASE -> "关闭";
            case SHIFTED -> automatic ? "自动开启" : "下一字母";
            case CAPS_LOCK -> "开启";
        };
    }
}
