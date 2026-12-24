package app.msime.android;

/**
 * 工具栏左上角自定义图标的几何规则：选中图片先按采样解码，再居中裁成正方形，最后缩到
 * {@link #ICON_EDGE} 见方存 PNG。图标位本身是正方形，居中裁剪能填满整格、不留边；
 * 代价是长边两端会被裁掉，主体不在画面中央的图要先自己裁好。
 */
public final class ToolbarBrandIconPolicy {
    /** 存盘的图标边长（像素）。工具栏图标位约 24 dp，xxxhdpi 下约 96 px，256 留足余量又不占地方。 */
    public static final int ICON_EDGE = 256;
    /** 解码目标长边：裁剪前保留两倍于存盘尺寸，缩放时才不糊。 */
    public static final int DECODE_EDGE = ICON_EDGE * 2;

    private ToolbarBrandIconPolicy() {}

    /**
     * 居中裁剪的正方形区域，返回 {@code {left, top, side}}；宽高任一无效时返回 null。
     * side 取短边，left/top 把正方形放在画面中央（奇数差向下取整，多出的一像素留在右/下）。
     */
    public static int[] centerCropSquare(int width, int height) {
        if (width <= 0 || height <= 0) return null;
        int side = Math.min(width, height);
        return new int[] {(width - side) / 2, (height - side) / 2, side};
    }

    /**
     * 解码采样值（二次幂）：让解码后短边仍不小于 {@link #DECODE_EDGE}，裁出的正方形才够缩到
     * {@link #ICON_EDGE} 不糊；原图短边已经更小时不采样（采样只会更糊）。宽高无效返回 0。
     */
    public static int sampleSize(int width, int height) {
        if (width <= 0 || height <= 0) return 0;
        int shorter = Math.min(width, height);
        int sample = 1;
        while (shorter / (sample * 2) >= DECODE_EDGE) sample *= 2;
        return sample;
    }
}
