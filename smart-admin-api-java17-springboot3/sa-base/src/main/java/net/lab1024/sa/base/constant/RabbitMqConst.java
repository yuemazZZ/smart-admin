package net.lab1024.sa.base.constant;

/**
 * RabbitMQ 常量
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
public class RabbitMqConst {

    /**
     * 默认业务交换机（Topic）
     */
    public static final String DEFAULT_EXCHANGE = "smart.admin.exchange";

    /**
     * 默认业务队列
     */
    public static final String DEFAULT_QUEUE = "smart.admin.queue";

    /**
     * 默认业务路由键
     */
    public static final String DEFAULT_ROUTING_KEY = "smart.admin.message";

    /**
     * 死信交换机
     */
    public static final String DEAD_LETTER_EXCHANGE = "smart.admin.dlx";

    /**
     * 死信队列
     */
    public static final String DEAD_LETTER_QUEUE = "smart.admin.dlq";

    /**
     * 死信路由键
     */
    public static final String DEAD_LETTER_ROUTING_KEY = "smart.admin.dead";

    private RabbitMqConst() {
    }
}
