package net.lab1024.sa.base.module.support.sse.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * SSE 跨实例广播消息（通过 Redis Pub/Sub 传递）
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SseMessage implements Serializable {

    /**
     * 目标用户 ID，为空表示不按用户定向
     */
    private Long userId;

    /**
     * 目标频道，为空表示不按频道定向
     */
    private String channel;

    /**
     * 是否广播给所有连接
     */
    private boolean broadcast;

    /**
     * 事件名称
     */
    private String event;

    /**
     * 事件数据
     */
    private Object data;
}
