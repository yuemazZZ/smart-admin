package net.lab1024.sa.base.module.support.sse;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import net.lab1024.sa.base.common.exception.BusinessException;
import net.lab1024.sa.base.config.SseProperties;
import net.lab1024.sa.base.module.support.sse.domain.SseMessage;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

/**
 * SSE 连接管理器：管理连接、事件推送、心跳与连接清理
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Slf4j
@Component
public class SseConnectionManager {

    /**
     * Redis SSE 广播主题
     */
    public static final String SSE_TOPIC = "smart:sse";

    private final SseProperties properties;

    private final TaskScheduler taskScheduler;

    private final StringRedisTemplate stringRedisTemplate;

    private final ObjectMapper objectMapper;

    /**
     * connectionId -> 连接信息
     */
    private final Map<String, SseConnection> connections = new ConcurrentHashMap<>();

    private ScheduledFuture<?> heartbeatFuture;

    public SseConnectionManager(SseProperties properties,
                                TaskScheduler taskScheduler,
                                StringRedisTemplate stringRedisTemplate,
                                ObjectMapper objectMapper) {
        this.properties = properties;
        this.taskScheduler = taskScheduler;
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        if (!properties.isEnabled()) {
            return;
        }
        if (properties.getHeartbeatInterval() != null
                && !properties.getHeartbeatInterval().isZero()
                && !properties.getHeartbeatInterval().isNegative()) {
            heartbeatFuture = taskScheduler.scheduleWithFixedDelay(this::heartbeat, properties.getHeartbeatInterval());
        }
    }

    /**
     * 建立 SSE 连接
     *
     * @param channel  频道，默认 default
     * @param clientId 客户端标识，同一频道同一客户端重连时会替换旧连接
     * @param userId   当前登录用户 ID
     */
    public SseEmitter connect(String channel, String clientId, Long userId, String tokenValue) {
        if (!properties.isEnabled()) {
            throw new BusinessException("SSE 未启用");
        }

        String finalChannel = StringUtils.isBlank(channel) ? "default" : channel;
        String finalClientId = StringUtils.isBlank(clientId)
                ? UUID.randomUUID().toString().replace("-", "")
                : clientId;
        String connectionId = finalChannel + ":" + finalClientId;
        // 重连替换旧连接时不计入新增连接，避免达到上限后无法重连
        if (connections.size() >= properties.getMaxConnections() && !connections.containsKey(connectionId)) {
            throw new BusinessException("SSE 连接数已达上限，请稍后重试");
        }

        long timeout = properties.getTimeout() == null ? 0L : Math.max(properties.getTimeout().toMillis(), 0L);
        SseEmitter emitter = new SseEmitter(timeout);
        SseConnection connection = new SseConnection(connectionId, finalChannel, finalClientId, userId, tokenValue, emitter);

        SseConnection oldConnection = connections.put(connectionId, connection);
        if (oldConnection != null) {
            try {
                oldConnection.emitter.complete();
            } catch (Exception ignored) {
                // 旧连接可能已断开
            }
        }

        emitter.onCompletion(() -> connections.remove(connectionId, connection));
        emitter.onTimeout(() -> {
            connections.remove(connectionId, connection);
            try {
                emitter.complete();
            } catch (Exception ignored) {
                // 连接已结束
            }
        });
        emitter.onError(e -> connections.remove(connectionId, connection));

        // 建立连接后先推送一次 connected 事件
        Map<String, Object> connectedData = new LinkedHashMap<>();
        connectedData.put("connectionId", connectionId);
        connectedData.put("channel", finalChannel);
        connectedData.put("clientId", finalClientId);
        connectedData.put("userId", userId);
        connectedData.put("time", LocalDateTime.now());
        try {
            emitter.send(buildEvent("connected", connectedData));
        } catch (IOException e) {
            connections.remove(connectionId, connection);
            log.warn("SSE 建立连接失败: connectionId={}, 原因={}", connectionId, e.getMessage());
            throw new BusinessException("SSE 连接初始化失败");
        }
        return emitter;
    }

    /**
     * 推送给指定用户的所有连接
     */
    public int sendToUser(Long userId, String eventName, Object data) {
        if (userId == null) {
            return 0;
        }
        List<SseConnection> targets = new ArrayList<>();
        for (SseConnection connection : connections.values()) {
            if (userId.equals(connection.userId)) {
                targets.add(connection);
            }
        }
        return send(targets, eventName, data);
    }

    /**
     * 推送给指定频道的所有连接
     */
    public int sendToChannel(String channel, String eventName, Object data) {
        if (StringUtils.isBlank(channel)) {
            return 0;
        }
        List<SseConnection> targets = new ArrayList<>();
        for (SseConnection connection : connections.values()) {
            if (channel.equals(connection.channel)) {
                targets.add(connection);
            }
        }
        return send(targets, eventName, data);
    }

    /**
     * 广播给所有连接
     */
    public int broadcast(String eventName, Object data) {
        return send(new ArrayList<>(connections.values()), eventName, data);
    }

    /**
     * 当前连接数量
     */
    public int getConnectionCount() {
        return connections.size();
    }

    /**
     * 断开连接（仅允许断开当前用户自己的连接）
     */
    public boolean disconnect(String channel, String clientId, Long userId) {
        if (userId == null || StringUtils.isBlank(clientId)) {
            return false;
        }
        String finalChannel = StringUtils.isBlank(channel) ? "default" : channel;
        String connectionId = finalChannel + ":" + clientId;
        SseConnection connection = connections.get(connectionId);
        if (connection == null || !userId.equals(connection.userId)) {
            return false;
        }
        connections.remove(connectionId, connection);
        try {
            connection.emitter.complete();
        } catch (Exception ignored) {
            // 连接已结束
        }
        return true;
    }

    /**
     * 关闭指定 Token 对应的 SSE 连接（退出登录、踢下线、顶号时调用）
     */
    public int disconnectByToken(String tokenValue) {
        if (StringUtils.isBlank(tokenValue)) {
            return 0;
        }
        int count = 0;
        for (SseConnection connection : new ArrayList<>(connections.values())) {
            if (tokenValue.equals(connection.tokenValue)
                    && connections.remove(connection.connectionId, connection)) {
                closeQuietly(connection.emitter);
                count++;
            }
        }
        return count;
    }

    /**
     * 关闭指定用户的全部 SSE 连接
     */
    public int disconnectByUser(Long userId) {
        if (userId == null) {
            return 0;
        }
        int count = 0;
        for (SseConnection connection : new ArrayList<>(connections.values())) {
            if (userId.equals(connection.userId)
                    && connections.remove(connection.connectionId, connection)) {
                closeQuietly(connection.emitter);
                count++;
            }
        }
        return count;
    }

    private void closeQuietly(SseEmitter emitter) {
        try {
            emitter.complete();
        } catch (Exception ignored) {
            // 连接已结束
        }
    }

    // ==================== 多实例广播（Redis Pub/Sub） ====================

    /**
     * 跨实例推送给指定用户
     * <p>
     * 所有实例都会收到 Redis 广播，但只有持有该用户连接的实例会真正推送，
     * 因此多实例部署时请使用 publishToUser / publishToChannel / publishAll。
     */
    public void publishToUser(Long userId, String eventName, Object data) {
        if (userId == null) {
            return;
        }
        publish(SseMessage.builder().userId(userId).event(eventName).data(data).build());
    }

    /**
     * 跨实例推送给指定频道
     */
    public void publishToChannel(String channel, String eventName, Object data) {
        if (StringUtils.isBlank(channel)) {
            return;
        }
        publish(SseMessage.builder().channel(channel).event(eventName).data(data).build());
    }

    /**
     * 跨实例广播给所有连接
     */
    public void publishAll(String eventName, Object data) {
        publish(SseMessage.builder().broadcast(true).event(eventName).data(data).build());
    }

    private void publish(SseMessage message) {
        if (!properties.isEnabled()) {
            return;
        }
        try {
            stringRedisTemplate.convertAndSend(SSE_TOPIC, objectMapper.writeValueAsString(message));
        } catch (Exception e) {
            log.error("SSE Redis 广播失败，降级为本机推送: 原因={}", e.getMessage(), e);
            deliverLocal(message);
        }
    }

    /**
     * 接收 Redis 广播消息并推送给本机连接
     */
    public void onRedisMessage(String json) {
        if (StringUtils.isBlank(json)) {
            return;
        }
        try {
            SseMessage message = objectMapper.readValue(json, SseMessage.class);
            deliverLocal(message);
        } catch (Exception e) {
            log.error("SSE Redis 广播消息解析失败: {}", e.getMessage(), e);
        }
    }

    private void deliverLocal(SseMessage message) {
        if (message.isBroadcast()) {
            broadcast(message.getEvent(), message.getData());
        } else if (message.getUserId() != null) {
            sendToUser(message.getUserId(), message.getEvent(), message.getData());
        } else if (StringUtils.isNotBlank(message.getChannel())) {
            sendToChannel(message.getChannel(), message.getEvent(), message.getData());
        }
    }

    private int send(Collection<SseConnection> targets, String eventName, Object data) {
        int successCount = 0;
        for (SseConnection connection : targets) {
            if (send(connection, eventName, data)) {
                successCount++;
            }
        }
        return successCount;
    }

    private boolean send(SseConnection connection, String eventName, Object data) {
        try {
            connection.emitter.send(buildEvent(eventName, data));
            return true;
        } catch (Exception e) {
            log.debug("SSE 推送失败，移除连接: connectionId={}, 原因={}", connection.connectionId, e.getMessage());
            connections.remove(connection.connectionId, connection);
            try {
                connection.emitter.completeWithError(e);
            } catch (Exception ignored) {
                // 连接已结束
            }
            return false;
        }
    }

    private SseEmitter.SseEventBuilder buildEvent(String eventName, Object data) {
        String finalEventName = StringUtils.isBlank(eventName) ? "message" : eventName;
        SseEmitter.SseEventBuilder builder = SseEmitter.event()
                .id(UUID.randomUUID().toString())
                .name(finalEventName)
                .reconnectTime(properties.getRetryInterval());
        if (data == null) {
            builder.data("", MediaType.TEXT_PLAIN);
        } else if (data instanceof String) {
            builder.data(data, MediaType.TEXT_PLAIN);
        } else {
            builder.data(data, MediaType.APPLICATION_JSON);
        }
        return builder;
    }

    /**
     * 心跳保活：发送 SSE 注释行，浏览器 EventSource 不会触发 onmessage
     */
    private void heartbeat() {
        if (connections.isEmpty()) {
            return;
        }
        for (SseConnection connection : new ArrayList<>(connections.values())) {
            try {
                connection.emitter.send(SseEmitter.event().comment("heartbeat"));
            } catch (Exception e) {
                connections.remove(connection.connectionId, connection);
                try {
                    connection.emitter.completeWithError(e);
                } catch (Exception ignored) {
                    // 连接已结束
                }
            }
        }
    }

    @PreDestroy
    public void destroy() {
        if (heartbeatFuture != null) {
            heartbeatFuture.cancel(false);
        }
        for (SseConnection connection : connections.values()) {
            try {
                connection.emitter.complete();
            } catch (Exception ignored) {
                // 连接已结束
            }
        }
        connections.clear();
    }

    private static class SseConnection {

        private final String connectionId;

        private final String channel;

        private final String clientId;

        private final Long userId;

        private final String tokenValue;

        private final SseEmitter emitter;

        private SseConnection(String connectionId, String channel, String clientId, Long userId, String tokenValue, SseEmitter emitter) {
            this.connectionId = connectionId;
            this.channel = channel;
            this.clientId = clientId;
            this.userId = userId;
            this.tokenValue = tokenValue;
            this.emitter = emitter;
        }
    }
}
