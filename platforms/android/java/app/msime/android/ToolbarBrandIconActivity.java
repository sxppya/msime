package app.msime.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

/**
 * 工具栏左上角图标的选图桥：输入法服务没有 Activity 窗口，点品牌键先起这个透明 Activity，
 * 它弹「更换图标 / 恢复默认图标」再拉系统图片选择器（{@code ACTION_GET_CONTENT}，不需要相册权限，
 * 选中图片的临时读授权随结果回来）。处理与存盘见 {@link ToolbarBrandIconStore}，存好后键盘
 * 按文件身份变化自己换上新图标，这里不回调用服务。
 */
public final class ToolbarBrandIconActivity extends Activity {
    private static final int REQUEST_PICK_IMAGE = 1;
    private static final String STATE_PICKING = "picking";
    private boolean picking;

    public static void launch(Context context) {
        Intent intent = new Intent(context, ToolbarBrandIconActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        context.startActivity(intent);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScreenCaptureProtection.apply(this);
        picking = state != null && state.getBoolean(STATE_PICKING, false);
        // 选图期间旋转重建时不重复弹菜单，结果会回到这个新实例。
        if (picking) return;
        boolean hasCustom = ToolbarBrandIconStore.hasCustomIcon(this);
        String[] items = hasCustom
            ? new String[] {"从相册选择图片", "恢复默认图标"}
            : new String[] {"从相册选择图片"};
        ScreenCaptureProtection.show(new AlertDialog.Builder(this)
            .setTitle("工具栏图标")
            .setItems(items, (dialog, which) -> {
                if (which == 0) pickImage();
                else restoreDefault();
            })
            .setNegativeButton("取消", (dialog, which) -> finish())
            .setOnCancelListener(dialog -> finish())
            .create());
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean(STATE_PICKING, picking);
    }

    private void pickImage() {
        picking = true;
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT)
            .setType("image/*")
            .addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(intent, REQUEST_PICK_IMAGE);
        } catch (RuntimeException unavailable) {
            picking = false;
            toast("没有可用的图片选择器");
            finish();
        }
    }

    private void restoreDefault() {
        boolean cleared = ToolbarBrandIconStore.clear(this);
        toast(cleared ? "已恢复默认图标" : "恢复默认图标失败");
        finish();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        picking = false;
        Uri uri = data == null ? null : data.getData();
        if (requestCode != REQUEST_PICK_IMAGE || resultCode != RESULT_OK || uri == null) {
            finish();
            return;
        }
        // 解码与写盘放后台，选图授权只在这次结果里有效，趁 Activity 还在就处理完再关。
        Context application = getApplicationContext();
        new Thread(() -> {
            boolean saved = ToolbarBrandIconStore.saveFromUri(application, uri);
            runOnUiThread(() -> {
                toast(saved ? "工具栏图标已更换" : "这张图片读不了，换一张试试");
                finish();
            });
        }, "toolbar-brand-icon").start();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
