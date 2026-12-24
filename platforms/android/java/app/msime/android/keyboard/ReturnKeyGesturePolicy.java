package app.msime.android;

/**
 * 回车键一次按压的滑动判定：上滑打开本机历史剪贴板面板（不分长短），左滑打开常用语面板。
 *
 * <p>阈值与字母键手势同一量级：沿方向位移严格超过 {@link SwipeHintPolicy#THRESHOLD_DP}
 * （「滑动距离」出厂值 14 dp）且该方向位移大于另一轴才触发。触发后滑回阈值一半以内取消
 * （与 {@link SymbolSwipe} 同一套规则），松手什么都不执行，再滑过阈值重新触发；触发后
 * 改向（上滑改左滑或反之）按当前位移重新判定。没触发过的按压松手仍是普通点按，
 * 长按由调用方的计时决定，这里不参与。
 */
public final class ReturnKeyGesturePolicy {
    /** 这次按压松手时要执行的动作。 */
    public enum Action {
        /** 没触发手势：普通点按（或已滑回取消，见 {@link Gesture#disarmed}）。 */
        NONE,
        /** 上滑：打开本机历史剪贴板面板。 */
        CLIPBOARD,
        /** 左滑：打开常用语面板。 */
        PHRASES
    }

    private ReturnKeyGesturePolicy() {}

    /** 按当前位移判定动作（dp，向右/向下为正）。 */
    public static Action classify(float dxDp, float dyDp) {
        float up = -dyDp;
        float left = -dxDp;
        if (up > SwipeHintPolicy.THRESHOLD_DP && up > Math.abs(dxDp)) return Action.CLIPBOARD;
        if (left > SwipeHintPolicy.THRESHOLD_DP && left > Math.abs(dyDp)) return Action.PHRASES;
        return Action.NONE;
    }

    /** 一个回车键一次按压的状态；每次按下用 {@link #start} 复位。 */
    public static final class Gesture {
        private Action action = Action.NONE;
        private Action disarmedAction = Action.NONE;
        private boolean disarmed;

        public void start() {
            action = Action.NONE;
            disarmedAction = Action.NONE;
            disarmed = false;
        }

        /**
         * 手指移动到相对按下点的位移（dp）。
         *
         * @return 动作或取消状态是否变化（调用方据此刷新气泡）
         */
        public boolean move(float dxDp, float dyDp) {
            Action before = action;
            boolean beforeDisarmed = disarmed;
            Action next = classify(dxDp, dyDp);
            if (next != Action.NONE) {
                action = next;
                disarmed = false;
            } else if (action != Action.NONE && slidBack(dxDp, dyDp)) {
                disarmedAction = action;
                action = Action.NONE;
                disarmed = true;
            }
            // 已触发又只是斜着漂移（没滑回、也没改向成立）时保持已触发的动作，
            // 与字母键符号滑动只认滑回取消一致。
            return action != before || disarmed != beforeDisarmed;
        }

        /** 沿已触发方向的位移退回阈值一半以内。 */
        private boolean slidBack(float dxDp, float dyDp) {
            float along = action == Action.PHRASES ? -dxDp : -dyDp;
            return along <= SwipeHintPolicy.THRESHOLD_DP / 2f;
        }

        /** 松手要执行的动作；{@link Action#NONE} 时看 {@link #disarmed} 区分点按与取消。 */
        public Action action() { return action; }

        /** 触发过又滑回取消：松手什么都不执行，也不补点按。 */
        public boolean disarmed() { return disarmed; }

        /** 气泡此刻该显示的动作（取消待命时显示被取消的那个，画淡由调用方按 {@link #disarmed} 定）。 */
        public Action previewAction() { return disarmed ? disarmedAction : action; }
    }
}
