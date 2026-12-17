package net.lab1024.sa.admin.module.business.mqdemo.consumer;

import lombok.extern.slf4j.Slf4j;
import net.lab1024.sa.admin.module.business.mqdemo.constant.MqDemoConst;
import net.lab1024.sa.admin.module.business.mqdemo.domain.MqDemoMessage;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * RabbitMQ 示例：延迟消息到期后的消费者
 * <p>
 * 延迟队列中的消息 TTL 到期后，通过死信交换机转发到本队列；
 * 本消费者处理失败同样会重试，最终进入死信队列。
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Slf4j
@Component
public class MqDemoDelayConsumer {

    @RabbitListener(queues = MqDemoConst.DELAY_PROCESS_QUEUE)
    public void onMessage(MqDemoMessage message) {
        log.info("【延迟消息】到期处理: messageId={}, content={}, createTime={}",
                message.getMessageId(), message.getContent(), message.getCreateTime());
        if (message.shouldFail()) {
            throw new RuntimeException("模拟延迟消息消费失败: " + message.getMessageId());
        }
        log.info("【延迟消息】处理成功: messageId={}", message.getMessageId());
    }
}
