package dev.yapi.bootstrap.installer;

import dev.yapi.bootstrap.AbstractIntegrationTest;
import dev.yapi.domain.user.User;
import dev.yapi.domain.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 安装向导测试：直接反射调用 createAdmin()，验证 admin 账号可被创建。
 *
 * <p>避开 {@code --install} 的 {@code System.exit} 路径；测试 createAdmin 私有方法的副作用。
 */
@SpringBootTest(properties = {
    "yapi.admin-account=installer-admin@test.local",
    "yapi.admin-password=TestAdmin@1234",
    "yapi.installed=true"
})
class InstallerTest extends AbstractIntegrationTest {

    @Autowired dev.yapi.bootstrap.InstallerService installer;
    @Autowired UserRepository userRepository;

    @Test
    void createAdmin_creates_admin_account() throws Exception {
        Method m = dev.yapi.bootstrap.InstallerService.class.getDeclaredMethod("createAdmin");
        m.setAccessible(true);
        m.invoke(installer);

        User admin = userRepository.findByEmail("installer-admin@test.local").orElse(null);
        assertNotNull(admin, "createAdmin 后 admin 账号应存在");
        assertTrue("admin".equalsIgnoreCase(admin.role()), "role 应为 admin");
    }
}
