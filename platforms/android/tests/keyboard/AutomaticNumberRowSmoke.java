package app.msime.android;

/**
 * 自动数字行只由具名终端触发（密码框不触发是用户定制，真实密码框由设备用例
 * AutomaticNumberRowDeviceSmoke 断言）、同一应用内跨输入框保留、换到别的应用或
 * 输入法切换时复位，以及手动关闭开关时复位（#10878）。
 */
public final class AutomaticNumberRowSmoke {
    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError(label);
    }

    public static void main(String[] args) {
        // 普通应用（账号框、密码框都在其中）不触发：策略只看包名，不看输入框类型。
        for (String other : new String[] {null, "", "org.connectbot.fake", "app.example.synthetic"}) {
            AutomaticNumberRow row = new AutomaticNumberRow();
            check(!row.enabled(false), "starts disabled");
            row.enterEditor(other);
            check(!row.enabled(false), "ordinary app does not activate");
            check(row.enabled(true), "manual preference still shows the row");
        }
        for (String terminal : new String[] {"org.connectbot", "com.sonelli.juicessh"}) {
            AutomaticNumberRow row = new AutomaticNumberRow();
            row.enterEditor(terminal);
            check(row.enabled(false), "named terminal activates");
            row.enterEditor(terminal);
            check(row.enabled(false), "ordinary editor in the same terminal retains");
            row.inputMethodChanged();
            check(!row.enabled(false), "IME switch clears automatic mode");
            check(row.enabled(true), "manual preference survives");
            row.enterEditor(terminal);
            check(row.enabled(false), "terminal reactivates after IME switch");
        }
        // #10878：终端之后进别的应用，自动数字行不能一直留着。
        for (String next : new String[] {"app.example.other", null, ""}) {
            AutomaticNumberRow row = new AutomaticNumberRow();
            row.enterEditor("org.connectbot");
            row.enterEditor(next);
            check(!row.enabled(false), "ordinary editor in another app clears automatic mode");
            row.enterEditor("org.connectbot");
            check(row.enabled(false), "terminal reactivates by package");
        }
        {
            // 终端 → 另一个终端 → 回到普通应用：保留到最近一次触发的应用，离开即复位。
            AutomaticNumberRow row = new AutomaticNumberRow();
            row.enterEditor("org.connectbot");
            row.enterEditor("com.sonelli.juicessh");
            check(row.enabled(false), "second terminal keeps automatic mode");
            row.enterEditor("app.example.synthetic");
            check(!row.enabled(false), "leaving the latest trigger app clears");
        }
        {
            // 用户把「顶部数字行」从开改成关，同一应用里留着的自动数字行一起收起。
            AutomaticNumberRow row = new AutomaticNumberRow();
            row.enterEditor("org.connectbot");
            row.manualChanged(false, true);
            check(row.enabled(false), "turning the switch on keeps automatic mode");
            row.manualChanged(true, true);
            check(row.enabled(false), "unchanged switch keeps automatic mode");
            row.manualChanged(true, false);
            check(!row.enabled(false), "turning the switch off clears automatic mode");
            row.enterEditor("org.connectbot");
            check(row.enabled(false), "terminal reactivates after the switch was turned off");
        }
        AutomaticNumberRow row = new AutomaticNumberRow();
        row.enterEditor("org.connectbot");
        check(!KeyboardLayout.drawsNumberRow(row.enabled(false), KeyboardLayout.Layer.LETTERS,
            KeyboardLayout.STANDARD_TOUCH_LAYOUT, 400), "height limit still applies");
        System.out.println("Automatic number row: terminal-only trigger, same-app retention, app change, switch-off and IME reset passed");
    }
}
