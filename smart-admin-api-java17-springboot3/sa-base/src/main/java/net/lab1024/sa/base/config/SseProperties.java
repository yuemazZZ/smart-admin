package net.lab1024.sa.base.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * SSE 配置
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Data
@ConfigurationProperties(prefix = "smart.sse")
public class SseProperties {

    /**
     * 是否启用 SSE
     */
    private boolean enabled = true;

    /**
     * SSE 连接超时时间，0 表示不超时
     */
    private Duration timeout = Duration.ofMinutes(30);

    /**
     * 心跳间隔（发送 SSE 注释行保活）
     */
    private Duration heartbeatInterval = Duration.ofSeconds(30);

    /**
     * 浏览器 EventSource 断线重连间隔（毫秒）
     */
    private long retryInterval = 3000L;

    /**
     * 最大连接数
     */
    private int maxConnections = 1000;
}
