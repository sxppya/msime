import app.msime.android.ShiftTapPolicy;
import app.msime.android.ShiftTapPolicy.State;

public final class ShiftTapPolicySmoke {
    public static void main(String[] args) {
        ShiftTapPolicy shift = new ShiftTapPolicy();
        check(shift.state() == State.OFF && !shift.uppercase(), "starts off");
        check(shift.tap(1_000) == State.LOCKED && shift.locked() && shift.uppercase(),
            "one tap locks caps");
        shift.letterTyped();
        check(shift.state() == State.LOCKED, "caps lock survives letters");
        check(shift.tap(1_100) == State.OFF, "a second tap cancels caps lock");
        check(shift.tap(5_000) == State.LOCKED, "tap interval no longer matters");
        shift.reset();
        check(shift.state() == State.OFF, "reset");
        System.out.println("Android shift tap: single-tap caps lock and release passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
