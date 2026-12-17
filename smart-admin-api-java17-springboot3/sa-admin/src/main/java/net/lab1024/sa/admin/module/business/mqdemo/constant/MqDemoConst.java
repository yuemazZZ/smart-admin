package net.lab1024.sa.admin.module.business.mqdemo.constant;

/**
 * RabbitMQ 示例常量：普通消息、延迟消息、死信队列
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
public class MqDemoConst {

    // ---------------------------- 普通消息 ----------------------------

    public static final String NORMAL_EXCHANGE = "smart.admin.mqdemo.normal.exchange";

    public static final String NORMAL_QUEUE = "smart.admin.mqdemo.normal.queue";

    public static final String NORMAL_ROUTING_KEY = "smart.admin.mqdemo.normal";

    // ---------------------------- 延迟消息 ----------------------------

    /**
     * 延迟交换机：生产者发送到这里
     */
    public static final String DELAY_EXCHANGE = "smart.admin.mqdemo.delay.exchange";

    /**
     * 延迟队列：不消费，消息在此等待 TTL 到期后死信到延迟处理交换机
     */
    public static final String DELAY_QUEUE = "smart.admin.mqdemo.delay.queue";

    public static final String DELAY_ROUTING_KEY = "smart.admin.mqdemo.delay";

    /**
     * 延迟消息 TTL（毫秒），示例固定为 10 秒
     */
    public static final long DELAY_MILLIS = 10_000L;

    /**
     * 延迟到期后的处理交换机
     */
    public static final String DELAY_PROCESS_EXCHANGE = "smart.admin.mqdemo.delay.process.exchange";

    /**
     * 延迟到期后的处理队列：消费者监听这里
     */
    public static final String DELAY_PROCESS_QUEUE = "smart.admin.mqdemo.delay.process.queue";

    public static final String DELAY_PROCESS_ROUTING_KEY = "smart.admin.mqdemo.delay.process";

    // ---------------------------- 死信队列 ----------------------------

    public static final String DEAD_LETTER_EXCHANGE = "smart.admin.mqdemo.dlx";

    public static final String DEAD_LETTER_QUEUE = "smart.admin.mqdemo.dlq";

    public static final String DEAD_LETTER_ROUTING_KEY = "smart.admin.mqdemo.dead";

    private MqDemoConst() {
    }
}
