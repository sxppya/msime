package app.msime.android;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 从短信正文里提取验证码：只认带验证码关键词的短信，取离关键词最近的 4–8 位数字码，6 位优先。
 * 不依赖 Android，JVM 冒烟直接测；短信接收与复制在 {@code SmsVerificationCodeReceiver}。
 *
 * <p>误抄防护：金额（带 ¥/$/元或小数）、日期（带年月日）、电话（长数字串或连字符分段）、
 * 有效期分钟数、订单号/编号后的数字、贴着字母的数字串都不算候选。没有关键词或没有候选时返回 null，
 * 调用方什么都不复制。提取只在本机内存里完成，不落盘、不记日志。
 */
public final class SmsVerificationCodePolicy {
    /** 触发提取的关键词；英文按小写匹配，中文按原文匹配。 */
    private static final String[] KEYWORDS = {
        "验证码", "校验码", "动态码", "短信码", "一次性密码", "动态口令",
        "verification code", "verify code", "security code",
        "one-time code", "one time code", "one-time password", "one time password",
    };
    /** 候选码与关键词之间允许的最大间隔（字符数）；隔太远的数字多半是别的内容。 */
    private static final int MAX_KEYWORD_DISTANCE = 20;
    /** 非 6 位候选的距离罚分：同等接近时 6 位优先，明显更近的短码仍可胜出。 */
    private static final int NON_SIX_DIGIT_PENALTY = 8;
    /** 候选码前面出现这些词时，它是编号不是验证码。 */
    private static final String[] NUMBER_LABELS = {
        "订单号", "订单编号", "单号", "编号", "流水号", "运单号", "快递单号",
        "order no", "order number", "order id", "tracking",
    };

    private SmsVerificationCodePolicy() {}

    /** 提取验证码；短信为空、没有关键词或没有合格候选时返回 null。 */
    public static String extract(String message) {
        if (message == null || message.isEmpty()) return null;
        String text = normalizeDigits(message);
        String lower = text.toLowerCase(Locale.ROOT);
        List<int[]> keywords = keywordSpans(lower);
        if (keywords.isEmpty()) return null;
        String best = null;
        int bestScore = Integer.MAX_VALUE;
        int index = 0;
        while (index < text.length()) {
            if (!isDigit(text.charAt(index))) {
                index++;
                continue;
            }
            int start = index;
            while (index < text.length() && isDigit(text.charAt(index))) index++;
            int end = index;
            int length = end - start;
            if (length < 4 || length > 8) continue;
            if (excluded(text, lower, start, end)) continue;
            int distance = distanceToKeyword(keywords, start, end);
            if (distance > MAX_KEYWORD_DISTANCE) continue;
            int score = distance + (length == 6 ? 0 : NON_SIX_DIGIT_PENALTY);
            if (score < bestScore) {
                bestScore = score;
                best = text.substring(start, end);
            }
        }
        return best;
    }

    /** 全角数字转半角，其余原样；长度不变，下标与原文对齐。 */
    private static String normalizeDigits(String message) {
        StringBuilder out = null;
        for (int i = 0; i < message.length(); i++) {
            char c = message.charAt(i);
            if (c >= '０' && c <= '９') {
                if (out == null) out = new StringBuilder(message);
                out.setCharAt(i, (char) ('0' + c - '０'));
            }
        }
        return out == null ? message : out.toString();
    }

    private static List<int[]> keywordSpans(String lower) {
        List<int[]> spans = new ArrayList<>();
        for (String keyword : KEYWORDS) {
            int from = 0;
            while (true) {
                int at = lower.indexOf(keyword, from);
                if (at < 0) break;
                spans.add(new int[] {at, at + keyword.length()});
                from = at + keyword.length();
            }
        }
        // OTP 单独按词边界认，避免把别的英文词里的字母组合当关键词。
        int from = 0;
        while (true) {
            int at = lower.indexOf("otp", from);
            if (at < 0) break;
            boolean beforeOk = at == 0 || !isAsciiLetter(lower.charAt(at - 1));
            int after = at + 3;
            boolean afterOk = after >= lower.length() || !isAsciiLetter(lower.charAt(after));
            if (beforeOk && afterOk) spans.add(new int[] {at, after});
            from = at + 3;
        }
        return spans;
    }

    /** 候选码与最近关键词的间隔；重叠或紧贴时为 0。 */
    private static int distanceToKeyword(List<int[]> keywords, int start, int end) {
        int best = Integer.MAX_VALUE;
        for (int[] span : keywords) {
            int distance = start >= span[1] ? start - span[1]
                : end <= span[0] ? span[0] - end : 0;
            if (distance < best) best = distance;
        }
        return best;
    }

    /** 金额、日期、电话分段、有效期、编号、贴字母的数字串都不是验证码。 */
    private static boolean excluded(String text, String lower, int start, int end) {
        char before = start > 0 ? text.charAt(start - 1) : '\0';
        char after = end < text.length() ? text.charAt(end) : '\0';
        // 贴着字母的是编号/账号片段；贴着连字符或小数点的是电话分段或金额小数。
        if (isAsciiLetter(before) || isAsciiLetter(after)) return true;
        if (before == '-' || before == '.' || before == '/' || before == ':') return true;
        if (after == '-' || after == '/' || after == ':') return true;
        if (after == '.' && end + 1 < text.length() && isDigit(text.charAt(end + 1))) return true;
        // 金额：前面带货币符号，或后面紧跟「元」。
        if (before == '¥' || before == '￥' || before == '$' || after == '元') return true;
        // 百分比。
        if (after == '%' || after == '％') return true;
        // 日期与有效期：后面紧跟年月日时分秒等单位。
        if (after == '年' || after == '月' || after == '日' || after == '号') return true;
        if (startsWithAt(text, end, "分钟") || startsWithAt(text, end, "小时")
                || startsWithAt(text, end, "秒钟") || startsWithAt(text, end, "天内")) return true;
        // 编号标签紧贴在前面（中间只隔冒号、空格等分隔符）时是订单号之类。
        String head = lower.substring(Math.max(0, start - 16), start);
        for (String label : NUMBER_LABELS) {
            int at = head.lastIndexOf(label);
            if (at >= 0 && head.substring(at + label.length()).matches("[\\s:：#]*")) return true;
        }
        return false;
    }

    private static boolean startsWithAt(String text, int offset, String prefix) {
        return text.regionMatches(offset, prefix, 0, prefix.length());
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static boolean isAsciiLetter(char c) {
        return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z';
    }
}
