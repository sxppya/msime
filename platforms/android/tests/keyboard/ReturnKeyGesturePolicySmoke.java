import app.msime.android.ReturnKeyGesturePolicy;
import app.msime.android.ReturnKeyGesturePolicy.Action;
import app.msime.android.ReturnKeyGesturePolicy.Gesture;

public final class ReturnKeyGesturePolicySmoke {
    // 回车键约 60x52 dp：长距离上滑（访客切换）门槛是一个键高。
    private static final float KEY_W = 60f;
    private static final float KEY_H = 52f;

    public static void main(String[] args) {
        // 阈值与字母键同一量级：严格超过 14 dp 且方向占优才触发。
        check(ReturnKeyGesturePolicy.classify(0, -14, KEY_W, KEY_H) == Action.NONE,
            "14 dp up is not yet a swipe");
        check(ReturnKeyGesturePolicy.classify(0, -15, KEY_W, KEY_H) == Action.CLIPBOARD,
            "short up swipe opens clipboard");
        check(ReturnKeyGesturePolicy.classify(-15, 0, KEY_W, KEY_H) == Action.PHRASES,
            "left swipe opens phrases");
        check(ReturnKeyGesturePolicy.classify(-20, -25, KEY_W, KEY_H) == Action.CLIPBOARD,
            "dominant axis wins");
        check(ReturnKeyGesturePolicy.classify(20, 0, KEY_W, KEY_H) == Action.NONE,
            "right swipe does nothing");
        check(ReturnKeyGesturePolicy.classify(0, 30, KEY_W, KEY_H) == Action.NONE,
            "down swipe does nothing");

        // 长距离上滑保留本机/访客切换：至少一个键高、至多三个键高。
        check(ReturnKeyGesturePolicy.classify(0, -52, KEY_W, KEY_H) == Action.CLIPBOARD_MODE,
            "one key height up toggles clipboard mode");
        check(ReturnKeyGesturePolicy.classify(0, -156, KEY_W, KEY_H) == Action.CLIPBOARD_MODE,
            "three key heights up still toggles");
        check(ReturnKeyGesturePolicy.classify(0, -200, KEY_W, KEY_H) == Action.CLIPBOARD,
            "beyond that it is just the clipboard panel");

        Gesture gesture = new Gesture();
        gesture.start();
        check(!gesture.move(0, -10, KEY_W, KEY_H) && gesture.action() == Action.NONE
            && !gesture.disarmed(), "small move stays a tap");
        check(gesture.move(0, -20, KEY_W, KEY_H) && gesture.action() == Action.CLIPBOARD,
            "up swipe engages clipboard");
        check(gesture.move(-30, -5, KEY_W, KEY_H) && gesture.action() == Action.PHRASES,
            "changing direction reclassifies");
        check(gesture.move(-5, 0, KEY_W, KEY_H) && gesture.action() == Action.NONE
            && gesture.disarmed() && gesture.previewAction() == Action.PHRASES,
            "sliding back within half the threshold disarms");
        check(gesture.move(-20, 0, KEY_W, KEY_H) && gesture.action() == Action.PHRASES
            && !gesture.disarmed(), "swiping out again re-engages");
        check(gesture.move(0, -60, KEY_W, KEY_H)
            && gesture.action() == Action.CLIPBOARD_MODE, "long up swipe engages mode toggle");
        check(gesture.move(0, -20, KEY_W, KEY_H) && gesture.action() == Action.CLIPBOARD,
            "sliding back below a key height returns to clipboard panel");
        gesture.start();
        check(gesture.action() == Action.NONE && !gesture.disarmed(), "start resets");
        System.out.println("Android return key gesture: up clipboard, left phrases, long-up mode toggle passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
