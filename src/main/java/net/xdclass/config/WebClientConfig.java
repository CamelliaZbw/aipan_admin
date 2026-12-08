package net.xdclass.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Data
@Configuration
@ConfigurationProperties(prefix = "stream")
public class WebClientConfig {

    private String baseUrl;
    private String chatStreamPath;
    private Timeout timeout = new Timeout();
    private Pool pool = new Pool();

    /**
     * 超时配置嵌套类
     * <p>所有时间单位遵循Spring Boot的Duration格式（如：5s、2m）</p>
     */
    @Data
    public static class Timeout {
        private Duration connect;
        private Duration response;
        private Duration read;
        private Duration write;
    }

    /**
     * 连接池配置嵌套类
     * <p>用于配置HTTP连接池参数</p>
     */
    @Data
    public static class Pool {
        /**
         * 最大连接数（配置项：stream.pool.max-connections）
         */
        private int maxConnections;

        /**
         * 最大空闲时间（配置项：stream.pool.max-idle-time）
         */
        private Duration maxIdleTime;

        /**
         * 连接最大存活时间（配置项：stream.pool.max-life-time）
         */
        private Duration maxLifeTime;

        /**
         * 等待获取连接超时时间（配置项：stream.pool.pending-acquire-timeout）
         */
        private Duration pendingAcquireTimeout;

        /**
         * 后台清理间隔时间（配置项：stream.pool.evict-in-background）
         */
        private Duration evictInBackground;
    }


    @Bean
    public WebClient webClient(){
        // 创建连接池
        ConnectionProvider provider = ConnectionProvider.builder("stream-connection-pool")
                .maxConnections(pool.getMaxConnections())
                .maxIdleTime(pool.getMaxIdleTime())
                .maxLifeTime(pool.getMaxLifeTime())
                .pendingAcquireTimeout(pool.getPendingAcquireTimeout())
                .evictInBackground(pool.getEvictInBackground())
                .build();

        // 配置 HttpClient
        HttpClient httpClient = HttpClient.create(provider)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) timeout.getConnect().toMillis())
                .responseTimeout(timeout.getResponse())
                .doOnConnected(conn -> conn
                        .addHandlerLast(new ReadTimeoutHandler(timeout.getRead().getSeconds(), TimeUnit.SECONDS))
                        .addHandlerLast(new WriteTimeoutHandler(timeout.getWrite().getSeconds(), TimeUnit.SECONDS))
                );

        WebClient webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.TEXT_EVENT_STREAM_VALUE)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();

        return webClient;
    }


}
