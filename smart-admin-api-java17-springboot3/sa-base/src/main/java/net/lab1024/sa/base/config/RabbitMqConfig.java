package net.lab1024.sa.base.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import net.lab1024.sa.base.constant.RabbitMqConst;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.amqp.RabbitTemplateCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置
 * <p>
 * 连接信息、发送确认、消费重试等使用 spring.rabbitmq.* 配置；
 * 此处声明 JSON 消息转换器、默认业务交换机/队列/绑定及死信队列。
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Slf4j
@Configuration
public class RabbitMqConfig {

    /**
     * JSON 消息转换器：默认只信任本项目的类，避免反序列化任意类型
     */
    @Bean
    public MessageConverter rabbitMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTrustedPackages("net.lab1024.sa");
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }

    /**
     * 默认业务交换机、业务队列、死信交换机、死信队列及绑定关系
     */
    @Bean
    public Declarables smartAdminRabbitDeclarables() {
        TopicExchange exchange = ExchangeBuilder
                .topicExchange(RabbitMqConst.DEFAULT_EXCHANGE)
                .durable(true)
                .build();

        Queue queue = QueueBuilder
                .durable(RabbitMqConst.DEFAULT_QUEUE)
                .deadLetterExchange(RabbitMqConst.DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(RabbitMqConst.DEAD_LETTER_ROUTING_KEY)
                .build();

        Binding binding = BindingBuilder
                .bind(queue)
                .to(exchange)
                .with(RabbitMqConst.DEFAULT_ROUTING_KEY);

        DirectExchange deadLetterExchange = ExchangeBuilder
                .directExchange(RabbitMqConst.DEAD_LETTER_EXCHANGE)
                .durable(true)
                .build();

        Queue deadLetterQueue = QueueBuilder
                .durable(RabbitMqConst.DEAD_LETTER_QUEUE)
                .build();

        Binding deadLetterBinding = BindingBuilder
                .bind(deadLetterQueue)
                .to(deadLetterExchange)
                .with(RabbitMqConst.DEAD_LETTER_ROUTING_KEY);

        return new Declarables(exchange, queue, binding, deadLetterExchange, deadLetterQueue, deadLetterBinding);
    }

    /**
     * 发送确认与路由失败回调，便于排查消息未送达问题
     */
    @Bean
    public RabbitTemplateCustomizer rabbitTemplateCustomizer() {
        return rabbitTemplate -> {
            rabbitTemplate.setConfirmCallback((correlationData, ack, cause) -> {
                if (!ack) {
                    log.error("RabbitMQ 消息发送确认失败, correlationData={}, cause={}", correlationData, cause);
                }
            });
            rabbitTemplate.setReturnsCallback(returned -> log.error(
                    "RabbitMQ 消息路由失败, exchange={}, routingKey={}, replyCode={}, replyText={}",
                    returned.getExchange(), returned.getRoutingKey(), returned.getReplyCode(), returned.getReplyText()));
        };
    }
}
