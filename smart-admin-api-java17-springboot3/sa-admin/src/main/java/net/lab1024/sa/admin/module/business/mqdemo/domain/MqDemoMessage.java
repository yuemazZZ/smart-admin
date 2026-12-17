package net.lab1024.sa.admin.module.business.mqdemo.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * RabbitMQ 示例消息体
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MqDemoMessage implements Serializable {

    /**
     * 消息唯一标识，用于日志追踪与消费幂等
     */
    private String messageId;

    /**
     * 消息内容；内容包含 fail 时模拟消费失败，用于演示重试与死信
     */
    private String content;

    private LocalDateTime createTime;

    /**
     * 是否模拟消费失败（仅示例使用，不参与 JSON 序列化）
     */
    @JsonIgnore
    public boolean shouldFail() {
        return content != null && content.contains("fail");
    }
}
