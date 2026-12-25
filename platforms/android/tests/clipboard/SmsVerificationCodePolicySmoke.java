import app.msime.android.SmsVerificationCodePolicy;

/** 短信验证码提取：常见形态能取到码，金额、日期、电话、有效期、订单号不误抄；无关键词不提取。测试数据全是合成值。 */
public final class SmsVerificationCodePolicySmoke {
    private static void check(String message, String expected) {
        String actual = SmsVerificationCodePolicy.extract(message);
        if (expected == null ? actual != null : !expected.equals(actual))
            throw new AssertionError("extract(" + message + ") = " + actual + ", expected " + expected);
    }

    public static void main(String[] args) {
        // 常见形态。
        check("您的验证码是123456，5分钟内有效，请勿泄露。", "123456");
        check("【合成银行】123456（验证码），请勿泄露给任何人。", "123456");
        check("验证码：1234", "1234");
        check("Your verification code is 123456.", "123456");
        check("123456 is your verification code", "123456");
        check("【合成】校验码 654321，30分钟内有效", "654321");
        check("动态码：998877，请勿转发", "998877");
        check("短信码 112233", "112233");
        check("OTP: 445566", "445566");
        check("Your one-time password is 778899", "778899");
        check("验证码是１２３４５６", "123456");
        check("验证码 12345678", "12345678");
        check("验证码 12345", "12345");

        // 6 位优先：短码紧贴关键词、6 位码稍远时取 6 位；只有短码时取短码。
        check("验证码1234 567890", "567890");
        check("验证码是1234，5分钟内有效", "1234");

        // 误抄防护：金额、日期、电话、有效期、订单号不算候选，真码照样取到。
        check("消费1234.56元，验证码654321", "654321");
        check("金额123456元，您的验证码是654321", "654321");
        check("¥123456 已到账，验证码 654321", "654321");
        check("2026年12月25日，验证码123456", "123456");
        check("2026-12-25 验证码123456", "123456");
        check("如有疑问拨打4001234567，验证码123456", "123456");
        check("客服电话400-123-4567，验证码123456", "123456");
        check("订单号12345678，验证码654321", "654321");
        check("订单编号：87654321，校验码112233", "112233");
        check("验证码123456，1234分钟内有效", "123456");

        // 无关键词、无候选、只有干扰数字时不提取。
        check("您的包裹123456已到驿站，请及时取件", null);
        check("验证码5分钟内有效，请勿泄露", null);
        check("验证码已发送，请查收", null);
        check("订单号12345678已发货", null);
        check("您尾号1234的卡消费5678.90元", null);
        check("会议改到123456会议室", null);
        check("", null);
        check(null, null);

        // 贴字母的编号不是验证码；隔太远的数字不取。
        check("验证码见编号A123456", null);
        check("验证码已发送到您的手机，请注意查收并在页面中填写，参考号123456", null);
    }
}
