package app.msime.android;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.PersistableBundle;
import android.provider.Telephony;
import android.telephony.SmsMessage;

/**
 * 短信验证码自动复制：收到短信时提取验证码，只把码本身复制到系统剪贴板。
 *
 * <p>开关默认关（{@link AndroidLocalSettings#SMS_CODE_AUTO_COPY}），打开时才申请
 * `RECEIVE_SMS` 权限；每次收到短信都复查开关和权限，任一不满足就什么都不做。
 * 提取规则在 {@link SmsVerificationCodePolicy}。复制的 ClipData 标
 * `EXTRA_IS_SENSITIVE`，剪贴板历史与云同步按既有规则不记录、不上传敏感内容。
 * 短信原文和验证码都不写日志、不落盘。后台写剪贴板可能被系统或厂商 ROM 拦下，
 * 失败静默放弃，不崩、不重试。
 */
public final class SmsVerificationCodeReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null
                || !Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) return;
        try {
            if (context.checkSelfPermission(Manifest.permission.RECEIVE_SMS)
                    != PackageManager.PERMISSION_GRANTED) return;
            if (!AndroidLocalSettings.load(context)
                    .bool(AndroidLocalSettings.SMS_CODE_AUTO_COPY)) return;
            SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);
            if (messages == null || messages.length == 0) return;
            // 长短信多段 PDU 先拼完整再提取，关键词和验证码可能落在不同段里。
            StringBuilder body = new StringBuilder();
            for (SmsMessage message : messages) {
                if (message == null) continue;
                String part = message.getDisplayMessageBody();
                if (part == null) part = message.getMessageBody();
                if (part != null) body.append(part);
            }
            String code = SmsVerificationCodePolicy.extract(body.toString());
            if (code == null) return;
            ClipboardManager clipboard = context.getSystemService(ClipboardManager.class);
            if (clipboard == null) return;
            ClipData clip = ClipData.newPlainText("短信验证码", code);
            PersistableBundle extras = new PersistableBundle();
            extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true);
            clip.getDescription().setExtras(extras);
            clipboard.setPrimaryClip(clip);
        } catch (RuntimeException ignored) {
            // 权限被收回、PDU 解析失败或后台写剪贴板被拦都静默放弃，不影响短信本身。
        }
    }
}
