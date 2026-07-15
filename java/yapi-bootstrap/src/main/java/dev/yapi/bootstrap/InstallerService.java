package dev.yapi.bootstrap;

import dev.yapi.application.auth.AuthService;
import dev.yapi.domain.user.User;
import dev.yapi.domain.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * 启动时安装逻辑：
 * <ul>
 *   <li>命令行带 {@code --install} 参数：创建 admin 账号（密码读 YAPI_ADMIN_PASSWORD）</li>
 *   <li>正常启动且 {@code yapi.installed=false}：自动创建 admin 账号</li>
 * </ul>
 *
 * <p>替代原 {@code server/install.js}。
 */
@Component
public class InstallerService implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(InstallerService.class);

    private final UserRepository userRepository;
    private final AuthService authService;
    private final String adminAccount;
    private final String adminPassword;
    private final boolean installed;

    public InstallerService(
        UserRepository userRepository,
        AuthService authService,
        @Value("${yapi.admin-account:admin@admin.com}") String adminAccount,
        @Value("${yapi.admin-password:ymfe.org}") String adminPassword,
        @Value("${yapi.installed:false}") boolean installed
    ) {
        this.userRepository = userRepository;
        this.authService = authService;
        this.adminAccount = adminAccount;
        this.adminPassword = adminPassword;
        this.installed = installed;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean install = args.containsOption("install");

        if (install) {
            createAdmin();
            LOG.info("Install command finished. Admin account: {}", adminAccount);
            System.exit(0);
            return;
        }

        if (!installed) {
            if (userRepository.existsByEmail(adminAccount)) {
                LOG.info("Admin account already exists: {}", adminAccount);
                return;
            }
            createAdmin();
        }
    }

    void createAdmin() {
        if (adminPassword == null || adminPassword.length() < 4) {
            throw new IllegalStateException("YAPI_ADMIN_PASSWORD 未设置或过短（至少 4 字符）");
        }
        if (userRepository.existsByEmail(adminAccount)) {
            LOG.info("Admin account already exists: {}", adminAccount);
            return;
        }
        String hashed = authService.encodePassword(adminPassword);
        long now = Instant.now().getEpochSecond();
        String username = adminAccount.contains("@") ? adminAccount.substring(0, adminAccount.indexOf('@')) : adminAccount;
        User saved = userRepository.save(new User(
            null,
            username,
            hashed,
            adminAccount,
            java.util.UUID.randomUUID().toString().replace("-", ""),
            false,
            "admin",
            "site",
            Instant.ofEpochSecond(now),
            Instant.ofEpochSecond(now)
        ));
        LOG.info("Admin account created: id={}, email={}", saved.id(), saved.email());
    }
}
