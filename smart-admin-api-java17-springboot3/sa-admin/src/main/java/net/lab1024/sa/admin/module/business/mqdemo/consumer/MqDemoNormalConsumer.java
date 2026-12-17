package net.lab1024.sa.admin.module.business.mqdemo.consumer;

import lombok.extern.slf4j.Slf4j;
import net.lab1024.sa.admin.module.business.mqdemo.constant.MqDemoConst;
import net.lab1024.sa.admin.module.business.mqdemo.domain.MqDemoMessage;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * RabbitMQ 示例：普通消息消费者
 * <p>
 * 消费失败时抛出异常，框架按 spring.rabbitmq.listener.simple.retry 配置重试；
 * 重试耗尽后消息进入死信交换机 MqDemoConst.DEAD_LETTER_EXCHANGE，最终进入死信队列。
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Slf4j
@Component
public class MqDemoNormalConsumer {

    @RabbitListener(queues = MqDemoConst.NORMAL_QUEUE)
    public void onMessage(MqDemoMessage message) {
        log.info("【普通消息】开始消费: messageId={}, content={}", message.getMessageId(), message.getContent());
        if (message.shouldFail()) {
            // 模拟业务异常，触发重试；重试次数用尽后进入死信队列
            throw new RuntimeException("模拟普通消息消费失败: " + message.getMessageId());
        }
        log.info("【普通消息】消费成功: messageId={}", message.getMessageId());
    }
}
