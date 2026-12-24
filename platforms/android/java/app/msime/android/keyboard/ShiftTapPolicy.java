package app.msime.android;

/**
 * Shift 键的点按状态：点一次进入大写锁定持续大写，再点一次取消。生产的大小写状态在
 * {@link EnglishLetterCaseState}（含自动大写与辅助码一次性），这里是同一规则的简化版。
 */
public final class ShiftTapPolicy {
    /** ONCE 只为兼容旧调用方保留，点按不再进入一次性状态。 */
    public enum State { OFF, ONCE, LOCKED }

    private State state = State.OFF;

    public State state() { return state; }

    public boolean uppercase() { return state != State.OFF; }

    public boolean locked() { return state == State.LOCKED; }

    /** 点一次 Shift，返回之后的状态：未锁定时锁定，锁定时关闭。 */
    public State tap(long nowMs) {
        state = state == State.LOCKED ? State.OFF : State.LOCKED;
        return state;
    }

    /** 输入了一个字母：锁定保持；旧的一次性状态用完回到关闭。 */
    public void letterTyped() {
        if (state == State.ONCE) state = State.OFF;
    }

    /** 切换语言、层或输入框时复位。 */
    public void reset() {
        state = State.OFF;
    }
}
