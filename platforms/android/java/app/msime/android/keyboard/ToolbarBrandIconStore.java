package app.msime.android;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * 工具栏左上角自定义图标的存取：只存处理完的 {@link ToolbarBrandIconPolicy#ICON_EDGE} 见方 PNG
 * 在应用私有目录（{@code filesDir/toolbar-brand-icon.png}），不存原图、不记来源 URI，
 * 所以重启、重建输入视图后都在，删掉文件即恢复默认水杉标志。
 *
 * <p>选图在主进程的 {@code ToolbarBrandIconActivity} 里写文件，键盘在 {@code :ime} 进程里读；
 * 两边靠 {@link #stamp}（文件长度加修改时间）判断图标变没变，不走跨进程回调。
 */
public final class ToolbarBrandIconStore {
    private static final String FILE_NAME = "toolbar-brand-icon.png";

    private ToolbarBrandIconStore() {}

    public static File file(Context context) {
        return new File(context.getFilesDir(), FILE_NAME);
    }

    public static boolean hasCustomIcon(Context context) {
        File file = file(context);
        return file.isFile() && file.length() > 0;
    }

    /** 文件身份：不存在为 0，换图或恢复默认后必然不同（长度与修改时间一起算）。 */
    public static long stamp(Context context) {
        File file = file(context);
        if (!file.isFile()) return 0L;
        return file.length() * 31L + file.lastModified();
    }

    /** 读已存的图标；没有或文件损坏返回 null，调用方画默认标志。存盘图只有 256 见方，直接解码。 */
    public static Bitmap load(Context context) {
        File file = file(context);
        if (!file.isFile()) return null;
        try {
            return BitmapFactory.decodeFile(file.getAbsolutePath());
        } catch (RuntimeException | OutOfMemoryError unreadable) {
            return null;
        }
    }

    /** 恢复默认：删掉自定义图标文件。本来就没有也算成功。 */
    public static boolean clear(Context context) {
        File file = file(context);
        return !file.exists() || file.delete();
    }

    /**
     * 把选中的图片处理成图标存盘：先只读尺寸算采样（防大图 OOM），采样解码后按 EXIF 方向转正，
     * 居中裁成正方形（见 {@link ToolbarBrandIconPolicy}），缩到 256 见方写 PNG。
     * 先写临时文件再改名替换，写一半失败不会把旧图标弄坏。阻塞调用，放后台线程。
     *
     * @return 是否存好；图片读不了、解不了、写不进都返回 false，旧图标保持不变。
     */
    public static boolean saveFromUri(Context context, Uri uri) {
        Bitmap decoded = decodeSampled(context, uri);
        if (decoded == null) return false;
        Bitmap icon = null;
        try {
            int[] crop = ToolbarBrandIconPolicy.centerCropSquare(
                decoded.getWidth(), decoded.getHeight());
            if (crop == null) return false;
            Bitmap square = Bitmap.createBitmap(decoded, crop[0], crop[1], crop[2], crop[2]);
            icon = square.getWidth() == ToolbarBrandIconPolicy.ICON_EDGE ? square
                : Bitmap.createScaledBitmap(square, ToolbarBrandIconPolicy.ICON_EDGE,
                    ToolbarBrandIconPolicy.ICON_EDGE, true);
            if (icon != square && square != decoded) square.recycle();
            return writePng(context, icon);
        } catch (RuntimeException | OutOfMemoryError failed) {
            return false;
        } finally {
            if (icon != null && icon != decoded) icon.recycle();
            decoded.recycle();
        }
    }

    /** 只读尺寸算采样，再采样解码并按 EXIF 转正；任一步失败返回 null。 */
    private static Bitmap decodeSampled(Context context, Uri uri) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            if (input == null) return null;
            BitmapFactory.decodeStream(input, null, bounds);
        } catch (IOException | RuntimeException unreadable) {
            return null;
        }
        int sample = ToolbarBrandIconPolicy.sampleSize(bounds.outWidth, bounds.outHeight);
        if (sample == 0) return null;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        Bitmap decoded;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            if (input == null) return null;
            decoded = BitmapFactory.decodeStream(input, null, options);
        } catch (IOException | RuntimeException | OutOfMemoryError unreadable) {
            return null;
        }
        if (decoded == null) return null;
        Bitmap upright = applyExifOrientation(context, uri, decoded);
        if (upright != decoded) decoded.recycle();
        return upright;
    }

    /** 照片的 EXIF 方向 BitmapFactory 不认，不转正竖拍的图会横着当图标。读不到 EXIF 就按原样。 */
    private static Bitmap applyExifOrientation(Context context, Uri uri, Bitmap bitmap) {
        int orientation;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            if (input == null) return bitmap;
            orientation = new ExifInterface(input)
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException | RuntimeException unreadable) {
            return bitmap;
        }
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1, 1);
            case ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180);
            case ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1, -1);
            case ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.setRotate(90); matrix.postScale(-1, 1); }
            case ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90);
            case ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.setRotate(270); matrix.postScale(-1, 1); }
            case ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270);
            default -> { return bitmap; }
        }
        try {
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        } catch (RuntimeException | OutOfMemoryError failed) {
            return bitmap;
        }
    }

    private static boolean writePng(Context context, Bitmap icon) {
        File target = file(context);
        File temporary = new File(context.getFilesDir(), FILE_NAME + ".tmp");
        try (FileOutputStream output = new FileOutputStream(temporary)) {
            if (!icon.compress(Bitmap.CompressFormat.PNG, 100, output)) return false;
        } catch (IOException | RuntimeException unwritable) {
            temporary.delete();
            return false;
        }
        try {
            Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException | RuntimeException unmovable) {
            temporary.delete();
            return false;
        }
    }
}
