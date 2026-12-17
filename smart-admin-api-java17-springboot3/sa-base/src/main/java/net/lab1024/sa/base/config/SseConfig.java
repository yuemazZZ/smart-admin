package net.lab1024.sa.base.config;

import net.lab1024.sa.base.module.support.sse.SseConnectionManager;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import java.nio.charset.StandardCharsets;

/**
 * SSE 配置注册
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Configuration
@EnableConfigurationProperties(SseProperties.class)
public class SseConfig {

    /**
     * 监听 Redis SSE 广播主题，多实例部署时每个实例只推送本机连接
     */
    @Bean
    @ConditionalOnProperty(prefix = "smart.sse", name = "enabled", havingValue = "true", matchIfMissing = true)
    public RedisMessageListenerContainer sseRedisMessageListenerContainer(RedisConnectionFactory connectionFactory,
                                                                         SseConnectionManager sseConnectionManager) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(
                (message, pattern) -> sseConnectionManager.onRedisMessage(new String(message.getBody(), StandardCharsets.UTF_8)),
                new ChannelTopic(SseConnectionManager.SSE_TOPIC));
        return container;
    }
}
