package com.moa;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.mysql.MySQLContainer;

/** 같은 DB와 지정한 Redis를 보는 서버를 한 대 더 띄운다. */
public final class SecondServer implements AutoCloseable {

    private final ConfigurableApplicationContext context;

    public SecondServer(MySQLContainer mysql, GenericContainer<?> redis) {
        context = new SpringApplicationBuilder(MoaApplication.class).run(
                "--server.port=0",
                "--spring.datasource.url=" + mysql.getJdbcUrl(),
                "--spring.datasource.username=" + mysql.getUsername(),
                "--spring.datasource.password=" + mysql.getPassword(),
                "--spring.data.redis.host=" + redis.getHost(),
                "--spring.data.redis.port=" + redis.getFirstMappedPort());
    }

    public int port() {
        return context.getEnvironment().getRequiredProperty("local.server.port", Integer.class);
    }

    @Override
    public void close() {
        context.close();
    }
}
