package app.msime.android;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 按查询筛本机剪贴板历史、筛不出时说什么：键盘面板内搜索和应用里可搜索的剪贴板历史页（#5973）共用这一套规则。不依赖 Android，JVM 冒烟直接测；页面本身在 `home/ClipboardSearchPage`，只在 Gradle 构建里编译。
 *
 * <p>查询去掉首尾空白后按 {@link Locale#ROOT} 转小写，和每条文字转小写后做子串匹配；不按系统语言转换，土耳其语环境下 `I` 也照样匹配 `i`。结果保留共享存储给的顺序（置顶在前，然后按时间），不按匹配程度重排。本机历史上限 {@link ClipboardHistoryPolicy#LIMIT} 条，过滤是全量子串扫描，条数极大时每次改查询都要扫一遍全部文字；面板只懒渲染前几批卡片，不一次画出全部结果。空查询返回全部。只搜本机历史，不搜云端。
 */
public final class ClipboardSearchPolicy {
    /** 应用内搜索页的页面名（`PageId` 的枚举名），设置里打开；键盘进程不能引用 `home/` 的类，所以写成字符串，`check-host.sh` 核对两边一致。键盘面板顶行「搜索」在面板内搜，不再打开这一页。 */
    public static final String SEARCH_PAGE = "CLIPBOARD_SEARCH";

    private ClipboardSearchPolicy() {}

    /** 实际用来匹配的查询：去掉首尾空白，null 当作空。 */
    public static String query(String raw) {
        return TextPolicy.trimmed(raw);
    }

    /** 按查询筛出的条目，顺序不变；查询为空时是全部条目的副本。 */
    public static List<ClipboardHistory.Item> filter(List<ClipboardHistory.Item> items, String raw) {
        if (items == null) throw new IllegalArgumentException("No clipboard history");
        String needle = query(raw).toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) return new ArrayList<>(items);
        // 结果通常远少于全部历史，初始容量封顶，免得按 999999 条上限预分配。
        List<ClipboardHistory.Item> matched = new ArrayList<>(Math.min(items.size(), 1024));
        for (ClipboardHistory.Item item : items) {
            String text = item.text();
            // 原样包含就不用整条转小写（中文关键字多半走这里）；没包含再按原规则转小写比，
            // 大小写折叠的语义和以前一字不差。
            if (text.contains(needle) || text.toLowerCase(Locale.ROOT).contains(needle)) matched.add(item);
        }
        return matched;
    }

    /**
     * 打开编辑页时要编辑的条目：按文字在刚读到的历史里找那一条；那一条已经不在时为 null。
     *
     * <p>页面上的列表可能已经旧了：在应用里点按一条复制之后，键盘的复制监听会把它重新记一遍，共享存储给它换上新的时间戳并挪到最前，而这一页还显示着旧的。按列表里的旧时间戳算键，编辑页会说这一条已经不在了。共享存储按文字认条目（同一段文字只有一条），所以按文字找回现在的那一条。
     */
    public static ClipboardHistory.Item currentEditItem(List<ClipboardHistory.Item> items, String text) {
        if (items == null || text == null) return null;
        for (ClipboardHistory.Item item : items) {
            if (item.text().equals(text)) return item;
        }
        return null;
    }

    /** 有查询但一条也没筛出来时显示的话，带上用户输入的查询（去掉首尾空白）。 */
    public static String emptyMessage(String raw) {
        return "没有包含“" + query(raw) + "”的记录";
    }
}
