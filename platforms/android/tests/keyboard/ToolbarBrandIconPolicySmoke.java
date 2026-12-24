import app.msime.android.ToolbarBrandIconPolicy;
import java.util.Arrays;

public final class ToolbarBrandIconPolicySmoke {
    public static void main(String[] args) {
        check(Arrays.equals(ToolbarBrandIconPolicy.centerCropSquare(4000, 3000),
            new int[] {500, 0, 3000}), "landscape center crop");
        check(Arrays.equals(ToolbarBrandIconPolicy.centerCropSquare(3000, 4000),
            new int[] {0, 500, 3000}), "portrait center crop");
        check(Arrays.equals(ToolbarBrandIconPolicy.centerCropSquare(256, 256),
            new int[] {0, 0, 256}), "square stays whole");
        check(Arrays.equals(ToolbarBrandIconPolicy.centerCropSquare(101, 100),
            new int[] {0, 0, 100}), "odd difference stays right");
        check(ToolbarBrandIconPolicy.centerCropSquare(0, 100) == null, "zero width rejected");
        check(ToolbarBrandIconPolicy.centerCropSquare(100, -1) == null, "negative height rejected");

        check(ToolbarBrandIconPolicy.sampleSize(8000, 6000) == 8, "large photo sampled");
        check(ToolbarBrandIconPolicy.sampleSize(1024, 1024) == 2, "decode edge kept");
        check(ToolbarBrandIconPolicy.sampleSize(512, 512) == 1, "decode edge not sampled");
        check(ToolbarBrandIconPolicy.sampleSize(4000, 300) == 1, "short side governs sampling");
        check(ToolbarBrandIconPolicy.sampleSize(0, 100) == 0, "invalid size rejected");
        System.out.println("Android toolbar brand icon: center crop and sampling passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
