package com.moa;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.mysql.MySQLContainer;

/**
 * compose.yaml과 같은 이미지와 서버 옵션을 쓴다. 로컬 .env와 개발 DB 볼륨에는 의존하지 않는다.
 *
 * <p>{@code @TestConfiguration}을 붙이면 {@link SecondServer}가 컴포넌트 스캔으로 찾아 컨테이너를 또 띄운다.
 */
public class ContainerConfig {

    @Bean
    @ServiceConnection
    MySQLContainer mysql() {
        return new MySQLContainer("mysql:8.4")
                .withCommand("--character-set-server=utf8mb4",
                        "--collation-server=utf8mb4_0900_ai_ci",
                        "--default-time-zone=+00:00")
                .withUrlParam("connectionTimeZone", "UTC")
                .withUrlParam("forceConnectionTimeZoneToSession", "true");
    }

    @Bean
    @ServiceConnection(name = "redis")
    GenericContainer<?> redis() {
        return newRedis();
    }

    public static GenericContainer<?> newRedis() {
        return new GenericContainer<>("redis:8-alpine")
                .withCommand("redis-server", "--save", "", "--appendonly", "no")
                .withExposedPorts(6379);
    }
}
