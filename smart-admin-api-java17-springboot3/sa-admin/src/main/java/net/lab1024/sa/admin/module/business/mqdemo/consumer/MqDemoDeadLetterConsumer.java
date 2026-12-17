package net.lab1024.sa.admin.module.business.mqdemo.consumer;

import lombok.extern.slf4j.Slf4j;
import net.lab1024.sa.admin.module.business.mqdemo.constant.MqDemoConst;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * RabbitMQ 示例：死信消费者（消息“死后”的处理逻辑）
 * <p>
 * 当普通消息 / 延迟消息处理失败且重试耗尽后，消息会进入死信队列。
 * 这里记录死信的原始交换机、路由键、失败原因、重试次数及消息内容，
 * 生产环境可在此基础上扩展：落库、告警、人工排查后重投或归档。
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Slf4j
@Component
public class MqDemoDeadLetterConsumer {

    @RabbitListener(queues = MqDemoConst.DEAD_LETTER_QUEUE)
    public void onDeadLetter(Message message) {
        MessageProperties properties = message.getMessageProperties();
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        Map<String, ?> deathInfo = getFirstDeathInfo(properties);

        log.error("【死信消息】messageId={}, 原始交换机={}, 原始路由键={}, 死信原因={}, 重试次数={}, 死信时间={}, 消息内容={}",
                properties.getMessageId(),
                deathInfo.get("exchange"),
                deathInfo.get("routing-keys"),
                deathInfo.get("reason"),
                deathInfo.get("count"),
                deathInfo.get("time"),
                body);

        // ==================== 消息“死后”的处理逻辑 ====================
        // 1. 记录与告警：生产环境可落库（死信记录表）并发送告警通知
        // 2. 人工排查：根据 x-death 中的原始队列、原因和异常信息定位问题
        // 3. 人工重投：修复问题后，可通过 RabbitTemplate 重新发送到原交换机 / 路由键
        // 4. 归档/丢弃：确认无法处理时直接返回，方法正常结束即自动确认并丢弃
        //
        // 注意：死信消费者本身不要随意抛出异常，否则会按当前重试策略反复重试，
        // 仍失败的消息没有配置死信时会被丢弃或无限重投。
        handleDeadLetter(properties.getMessageId(), deathInfo, body);
    }

    private Map<String, ?> getFirstDeathInfo(MessageProperties properties) {
        List<Map<String, ?>> xDeathHeader = properties.getXDeathHeader();
        if (xDeathHeader == null || xDeathHeader.isEmpty()) {
            return Collections.emptyMap();
        }
        return xDeathHeader.get(0);
    }

    /**
     * 死信后续处理：示例仅记录日志，实际项目可在此扩展落库、告警、人工重投
     */
    private void handleDeadLetter(String messageId, Map<String, ?> deathInfo, String body) {
        // TODO 生产环境：写入死信记录表 / 发送告警 / 提供后台人工重投入口
        log.warn("死信已记录，等待人工处理: messageId={}, deathInfo={}, body={}", messageId, deathInfo, body);
    }
}
