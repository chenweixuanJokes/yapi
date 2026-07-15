package dev.yapi.infrastructure;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * 集成测试基类：用 TestContainers PG（与生产同镜像）起一个随机端口的新实例。
 */
@Testcontainers
public abstract class AbstractIntegrationTest {

    private static final DockerImageName IMAGE =
        DockerImageName.parse("docker.io/library/postgres:latest").asCompatibleSubstituteFor("postgres");

    @Container
    protected static final PostgreSQLContainer<?> PG = new PostgreSQLContainer<>(IMAGE)
        .withDatabaseName("yapi")
        .withUsername("yapi")
        .withPassword("yapi")
        .withReuse(false);

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", PG::getJdbcUrl);
        r.add("spring.datasource.username", PG::getUsername);
        r.add("spring.datasource.password", PG::getPassword);
        r.add("yapi.installed", () -> "true");
    }
}
