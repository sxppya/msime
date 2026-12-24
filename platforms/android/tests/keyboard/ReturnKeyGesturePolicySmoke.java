import app.msime.android.ReturnKeyGesturePolicy;
import app.msime.android.ReturnKeyGesturePolicy.Action;
import app.msime.android.ReturnKeyGesturePolicy.Gesture;

public final class ReturnKeyGesturePolicySmoke {
    public static void main(String[] args) {
        // 阈值与字母键同一量级：严格超过 14 dp 且方向占优才触发。
        check(ReturnKeyGesturePolicy.classify(0, -14) == Action.NONE,
            "14 dp up is not yet a swipe");
        check(ReturnKeyGesturePolicy.classify(0, -15) == Action.CLIPBOARD,
            "short up swipe opens clipboard");
        check(ReturnKeyGesturePolicy.classify(-15, 0) == Action.PHRASES,
            "left swipe opens phrases");
        check(ReturnKeyGesturePolicy.classify(-20, -25) == Action.CLIPBOARD,
            "dominant axis wins");
        check(ReturnKeyGesturePolicy.classify(20, 0) == Action.NONE,
            "right swipe does nothing");
        check(ReturnKeyGesturePolicy.classify(0, 30) == Action.NONE,
            "down swipe does nothing");

        // 上滑不分长短都只开本机历史剪贴板，不再有长上滑切访客。
        check(ReturnKeyGesturePolicy.classify(0, -52) == Action.CLIPBOARD,
            "one key height up still opens clipboard");
        check(ReturnKeyGesturePolicy.classify(0, -200) == Action.CLIPBOARD,
            "long up swipe still opens clipboard");

        Gesture gesture = new Gesture();
        gesture.start();
        check(!gesture.move(0, -10) && gesture.action() == Action.NONE
            && !gesture.disarmed(), "small move stays a tap");
        check(gesture.move(0, -20) && gesture.action() == Action.CLIPBOARD,
            "up swipe engages clipboard");
        check(!gesture.move(0, -80) && gesture.action() == Action.CLIPBOARD,
            "swiping further up stays clipboard, no mode toggle");
        check(gesture.move(-30, -5) && gesture.action() == Action.PHRASES,
            "changing direction reclassifies");
        check(gesture.move(-5, 0) && gesture.action() == Action.NONE
            && gesture.disarmed() && gesture.previewAction() == Action.PHRASES,
            "sliding back within half the threshold disarms");
        check(gesture.move(-20, 0) && gesture.action() == Action.PHRASES
            && !gesture.disarmed(), "swiping out again re-engages");
        gesture.start();
        check(gesture.action() == Action.NONE && !gesture.disarmed(), "start resets");
        System.out.println("Android return key gesture: up clipboard, left phrases passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
