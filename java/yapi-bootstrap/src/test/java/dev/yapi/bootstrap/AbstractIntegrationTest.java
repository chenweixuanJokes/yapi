package dev.yapi.bootstrap;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Bootstrap 集成测试基类。
 *
 * <p>使用单例 PG 容器：所有继承本类的测试类共享同一个 PG 实例，避免 Spring 上下文缓存与
 * 容器生命周期不一致导致的连接失败。
 */
@Testcontainers
@TestPropertySource(properties = {
    "spring.flyway.enabled=true",
    "spring.flyway.locations=classpath:db/migration",
    "spring.flyway.clean-disabled=false",
    "yapi.installed=true"
})
public abstract class AbstractIntegrationTest {

    private static final DockerImageName IMAGE =
        DockerImageName.parse("docker.io/library/postgres:latest").asCompatibleSubstituteFor("postgres");

    /** 单例容器：所有测试共享。 */
    protected static final PostgreSQLContainer<?> PG = new PostgreSQLContainer<>(IMAGE)
        .withDatabaseName("yapi")
        .withUsername("yapi")
        .withPassword("yapi")
        .withReuse(true);

    static {
        PG.start();
    }

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", PG::getJdbcUrl);
        r.add("spring.datasource.username", PG::getUsername);
        r.add("spring.datasource.password", PG::getPassword);
        r.add("yapi.installed", () -> "true");
    }
}
