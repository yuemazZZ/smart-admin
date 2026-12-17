package net.lab1024.sa.admin.module.business.mqdemo.config;

import net.lab1024.sa.admin.module.business.mqdemo.constant.MqDemoConst;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 业务示例配置：普通消息、延迟消息（TTL + 死信）、死信队列
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Configuration
public class MqDemoRabbitConfig {

    @Bean
    public Declarables mqDemoRabbitDeclarables() {
        // ==================== 普通消息 ====================
        TopicExchange normalExchange = ExchangeBuilder
                .topicExchange(MqDemoConst.NORMAL_EXCHANGE)
                .durable(true)
                .build();

        Queue normalQueue = QueueBuilder
                .durable(MqDemoConst.NORMAL_QUEUE)
                .deadLetterExchange(MqDemoConst.DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(MqDemoConst.DEAD_LETTER_ROUTING_KEY)
                .build();

        Binding normalBinding = BindingBuilder
                .bind(normalQueue)
                .to(normalExchange)
                .with(MqDemoConst.NORMAL_ROUTING_KEY);

        // ==================== 延迟消息（TTL + 死信） ====================
        // 生产者 -> delay.exchange -> delay.queue（等待 TTL，不消费）
        // 到期后死信 -> delay.process.exchange -> delay.process.queue -> 延迟消费者
        DirectExchange delayExchange = ExchangeBuilder
                .directExchange(MqDemoConst.DELAY_EXCHANGE)
                .durable(true)
                .build();

        Queue delayQueue = QueueBuilder
                .durable(MqDemoConst.DELAY_QUEUE)
                .withArgument("x-message-ttl", (int) MqDemoConst.DELAY_MILLIS)
                .deadLetterExchange(MqDemoConst.DELAY_PROCESS_EXCHANGE)
                .deadLetterRoutingKey(MqDemoConst.DELAY_PROCESS_ROUTING_KEY)
                .build();

        Binding delayBinding = BindingBuilder
                .bind(delayQueue)
                .to(delayExchange)
                .with(MqDemoConst.DELAY_ROUTING_KEY);

        DirectExchange delayProcessExchange = ExchangeBuilder
                .directExchange(MqDemoConst.DELAY_PROCESS_EXCHANGE)
                .durable(true)
                .build();

        Queue delayProcessQueue = QueueBuilder
                .durable(MqDemoConst.DELAY_PROCESS_QUEUE)
                .deadLetterExchange(MqDemoConst.DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(MqDemoConst.DEAD_LETTER_ROUTING_KEY)
                .build();

        Binding delayProcessBinding = BindingBuilder
                .bind(delayProcessQueue)
                .to(delayProcessExchange)
                .with(MqDemoConst.DELAY_PROCESS_ROUTING_KEY);

        // ==================== 死信队列 ====================
        DirectExchange deadLetterExchange = ExchangeBuilder
                .directExchange(MqDemoConst.DEAD_LETTER_EXCHANGE)
                .durable(true)
                .build();

        Queue deadLetterQueue = QueueBuilder
                .durable(MqDemoConst.DEAD_LETTER_QUEUE)
                .build();

        Binding deadLetterBinding = BindingBuilder
                .bind(deadLetterQueue)
                .to(deadLetterExchange)
                .with(MqDemoConst.DEAD_LETTER_ROUTING_KEY);

        return new Declarables(
                normalExchange, normalQueue, normalBinding,
                delayExchange, delayQueue, delayBinding,
                delayProcessExchange, delayProcessQueue, delayProcessBinding,
                deadLetterExchange, deadLetterQueue, deadLetterBinding);
    }
}
