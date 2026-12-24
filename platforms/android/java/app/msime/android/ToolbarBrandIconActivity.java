package app.msime.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 工具栏左上角图标的选图桥：输入法服务没有 Activity 窗口，点品牌键先起这个透明 Activity，
 * 弹一个带当前图标预览的选择界面（预览按工具栏同款圆角绘制，见 {@link KeyboardBrandButton}），
 * 再拉系统图片选择器（{@code ACTION_GET_CONTENT}，不需要相册权限，选中图片的临时读授权随
 * 结果回来）。处理与存盘见 {@link ToolbarBrandIconStore}，存好后键盘按文件身份变化自己换上
 * 新图标，这里不回调用服务；选完/恢复后界面留在原地刷新预览，用户点「完成」关闭。
 */
public final class ToolbarBrandIconActivity extends Activity {
    private static final int REQUEST_PICK_IMAGE = 1;
    private static final String STATE_PICKING = "picking";
    private boolean picking;
    private AlertDialog dialog;

    public static void launch(Context context) {
        Intent intent = new Intent(context, ToolbarBrandIconActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        context.startActivity(intent);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScreenCaptureProtection.apply(this);
        picking = state != null && state.getBoolean(STATE_PICKING, false);
        // 选图期间旋转重建时不重复弹界面，结果会回到这个新实例。
        if (picking) return;
        showPicker();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean(STATE_PICKING, picking);
    }

    @Override protected void onDestroy() {
        if (dialog != null) dialog.dismiss();
        super.onDestroy();
    }

    /** 选择界面：当前图标大预览 + 说明 + 选图/恢复默认/完成，跟随系统深色模式。 */
    private void showPicker() {
        boolean night = DimensionPolicy.isNight(this);
        int foreground = night ? Color.rgb(238, 238, 240) : Color.rgb(28, 28, 30);
        int secondary = night ? Color.rgb(168, 168, 174) : Color.rgb(110, 110, 116);
        int surface = night ? Color.rgb(44, 44, 48) : Color.rgb(242, 242, 244);
        Bitmap custom = ToolbarBrandIconStore.load(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24), dp(20), dp(24), dp(16));

        // 预览底托：模拟工具栏那一格，图标本身用品牌键同款绘制（圆角半径边长 22%）。
        LinearLayout stage = new LinearLayout(this);
        stage.setGravity(Gravity.CENTER);
        stage.setBackground(rounded(surface, dp(20)));
        KeyboardBrandButton preview = new KeyboardBrandButton(this);
        preview.setCustomIcon(custom);
        preview.setClickable(false);
        preview.setFocusable(false);
        preview.setContentDescription(custom != null ? "当前自定义图标预览" : "默认图标预览");
        stage.addView(preview, new LinearLayout.LayoutParams(dp(96), dp(96)));
        root.addView(stage, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(128)));

        TextView caption = text(custom != null ? "当前图标" : "默认图标", 15, foreground, true);
        caption.setPadding(0, dp(14), 0, 0);
        root.addView(caption);
        TextView hint = text("图片会居中裁成正方形并按比例缩小，只保存在本机。", 13, secondary, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(8), dp(6), dp(8), dp(16));
        root.addView(hint);

        Button pick = actionButton("从相册选择图片", true, night);
        pick.setOnClickListener(view -> pickImage());
        root.addView(pick, buttonParams());
        if (custom != null) {
            Button restore = actionButton("恢复默认图标", false, night);
            restore.setOnClickListener(view -> restoreDefault());
            root.addView(restore, buttonParams());
        }
        Button done = actionButton("完成", false, night);
        done.setOnClickListener(view -> finish());
        root.addView(done, buttonParams());

        int theme = night
            ? android.R.style.Theme_Material_Dialog_NoActionBar
            : android.R.style.Theme_Material_Light_Dialog_NoActionBar;
        dialog = ScreenCaptureProtection.protect(new AlertDialog.Builder(this, theme)
            .setTitle("工具栏图标")
            .setView(root)
            .setOnCancelListener(d -> finish())
            .create());
        dialog.show();
    }

    private TextView text(String value, float sizeSp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        if (bold) view.setTypeface(view.getTypeface(), Typeface.BOLD);
        return view;
    }

    private Button actionButton(String label, boolean primary, boolean night) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(15);
        button.setAllCaps(false);
        int fill = primary
            ? Color.rgb(46, 125, 91)
            : night ? Color.rgb(58, 58, 62) : Color.rgb(232, 232, 236);
        button.setBackground(rounded(fill, dp(14)));
        button.setTextColor(primary ? Color.WHITE
            : night ? Color.rgb(238, 238, 240) : Color.rgb(28, 28, 30));
        return button;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        params.topMargin = dp(10);
        return params;
    }

    private GradientDrawable rounded(int color, int radiusPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radiusPx);
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void pickImage() {
        picking = true;
        if (dialog != null) dialog.dismiss();
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT)
            .setType("image/*")
            .addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(intent, REQUEST_PICK_IMAGE);
        } catch (RuntimeException unavailable) {
            picking = false;
            toast("没有可用的图片选择器");
            showPicker();
        }
    }

    private void restoreDefault() {
        boolean cleared = ToolbarBrandIconStore.clear(this);
        toast(cleared ? "已恢复默认图标" : "恢复默认图标失败");
        refreshPicker();
    }

    /** 选图/恢复后留在界面里刷新预览，让用户确认效果再点「完成」。 */
    private void refreshPicker() {
        if (dialog != null) dialog.dismiss();
        showPicker();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        picking = false;
        Uri uri = data == null ? null : data.getData();
        if (requestCode != REQUEST_PICK_IMAGE || resultCode != RESULT_OK || uri == null) {
            showPicker();
            return;
        }
        // 解码与写盘放后台，选图授权只在这次结果里有效，趁 Activity 还在就处理完。
        Context application = getApplicationContext();
        new Thread(() -> {
            boolean saved = ToolbarBrandIconStore.saveFromUri(application, uri);
            runOnUiThread(() -> {
                toast(saved ? "工具栏图标已更换" : "这张图片读不了，换一张试试");
                refreshPicker();
            });
        }, "toolbar-brand-icon").start();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
