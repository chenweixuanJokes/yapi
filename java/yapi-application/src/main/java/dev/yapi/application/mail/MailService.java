package dev.yapi.application.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * 邮件服务。对应原 {@code server/utils/commons.js::sendMail}。
 *
 * <p>5 个触发场景：
 * <ol>
 *   <li>注册成功通知（{@link #notifyRegister}）</li>
 *   <li>第三方登录创建账号（{@link #notifyThirdLogin}）</li>
 *   <li>接口更新通知（{@link #notifyInterfaceUpdate}）</li>
 *   <li>自动化测试失败通知（{@link #notifyTestFailure}）</li>
 *   <li>通用项目通知（{@link #notifyGeneric}）</li>
 * </ol>
 *
 * <p>{@code yapi.mail.enabled=false} 时静默跳过。
 */
@Service
public class MailService {

    private static final Logger LOG = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String from;

    public MailService(
        @Autowired(required = false) JavaMailSender mailSender,
        @Value("${yapi.mail.enabled:false}") boolean enabled,
        @Value("${yapi.mail.from:}") String from
    ) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
    }

    public void notifyRegister(String to, String username) {
        String content = "<h3>亲爱的用户：</h3><p>您好 " + username + "，欢迎注册 YApi 平台，您的邮箱账号是：" + to + "</p>";
        send(to, "注册成功", content);
    }

    public void notifyThirdLogin(String to) {
        String content = "<h3>亲爱的用户：</h3><p>您好，感谢使用 YApi 平台，你的邮箱账号是：" + to + "</p>";
        send(to, "登录成功", content);
    }

    public void notifyInterfaceUpdate(String to, String interfaceTitle, String modifier) {
        String content = "<h3>接口更新通知：</h3><p>" + modifier + " 修改了接口：" + interfaceTitle + "</p>";
        send(to, "接口更新", content);
    }

    public void notifyTestFailure(String to, String colName, String reason) {
        String content = "<h3>自动化测试失败：</h3><p>测试集合 " + colName + " 失败：" + reason + "</p>";
        send(to, "测试失败", content);
    }

    public void notifyGeneric(String to, String subject, String content) {
        send(to, subject, content);
    }

    private void send(String to, String subjectSuffix, String htmlContent) {
        if (!enabled || mailSender == null) {
            LOG.debug("Mail disabled or sender missing, skipping: to={} subject={}", to, subjectSuffix);
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(from == null || from.isBlank() ? "noreply@yapi.dev" : from);
            msg.setTo(to);
            msg.setSubject(subjectSuffix + " - YApi 平台");
            msg.setText(htmlContent.replaceAll("<[^>]*>", ""));
            mailSender.send(msg);
            LOG.info("Mail sent to {}: {}", to, subjectSuffix);
        } catch (Exception e) {
            LOG.error("Mail send error to={}: {}", to, e.getMessage());
        }
    }
}
