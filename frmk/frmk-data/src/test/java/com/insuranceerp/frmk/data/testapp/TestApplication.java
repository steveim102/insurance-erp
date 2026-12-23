package com.insuranceerp.frmk.data.testapp;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/** frmk-data 자동 설정을 실제 서비스처럼 띄워 보는 테스트용 앱. DB는 Docker로 띄운 PostgreSQL이다 */
@SpringBootApplication
public class TestApplication {

    static final String POSTGRES_IMAGE = "postgres:17-alpine";

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer(DockerImageName.parse(POSTGRES_IMAGE));
    }

    @Bean
    TestClock clock() {
        return new TestClock();
    }
}
