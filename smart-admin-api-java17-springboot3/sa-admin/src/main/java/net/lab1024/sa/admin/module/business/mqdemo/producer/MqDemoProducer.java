package net.lab1024.sa.admin.module.business.mqdemo.producer;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import net.lab1024.sa.admin.module.business.mqdemo.constant.MqDemoConst;
import net.lab1024.sa.admin.module.business.mqdemo.domain.MqDemoMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * RabbitMQ 示例生产者
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Slf4j
@Component
public class MqDemoProducer {

    @Resource
    private RabbitTemplate rabbitTemplate;

    /**
     * 发送普通消息
     */
    public String sendNormal(String content) {
        MqDemoMessage message = buildMessage(content);
        send(MqDemoConst.NORMAL_EXCHANGE, MqDemoConst.NORMAL_ROUTING_KEY, message);
        return message.getMessageId();
    }

    /**
     * 发送延迟消息：先进入延迟队列等待 TTL，到期后死信到延迟处理队列
     */
    public String sendDelay(String content) {
        MqDemoMessage message = buildMessage(content);
        send(MqDemoConst.DELAY_EXCHANGE, MqDemoConst.DELAY_ROUTING_KEY, message);
        return message.getMessageId();
    }

    private MqDemoMessage buildMessage(String content) {
        return MqDemoMessage.builder()
                .messageId(UUID.randomUUID().toString())
                .content(content)
                .createTime(LocalDateTime.now())
                .build();
    }

    private void send(String exchange, String routingKey, MqDemoMessage message) {
        CorrelationData correlationData = new CorrelationData(message.getMessageId());
        rabbitTemplate.convertAndSend(exchange, routingKey, message, correlationData);
        log.info("发送消息成功: messageId={}, exchange={}, routingKey={}, content={}",
                message.getMessageId(), exchange, routingKey, message.getContent());
    }
}
