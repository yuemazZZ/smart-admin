package net.lab1024.sa.admin.module.client.sse.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import net.lab1024.sa.base.common.util.SmartRequestUtil;
import net.lab1024.sa.base.common.domain.ResponseDTO;
import net.lab1024.sa.base.module.support.sse.SseConnectionManager;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 客户端 SSE 连接接口（后台用户与散户均可访问）
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Tag(name = "客户端-SSE")
@RestController
@RequestMapping("/client/sse")
public class ClientSseController {

    @Resource
    private SseConnectionManager sseConnectionManager;

    @Operation(summary = "建立 SSE 连接")
    @GetMapping(value = "/connect", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter connect(@RequestParam(required = false) String clientId,
                             @RequestParam(defaultValue = "default") String channel,
                             HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache");
        // 关闭 Nginx 缓冲，避免 SSE 消息被攒批或延迟
        response.setHeader("X-Accel-Buffering", "no");
        Long userId = SmartRequestUtil.getRequestUserId();
        return sseConnectionManager.connect(channel, clientId, userId, cn.dev33.satoken.stp.StpUtil.getTokenValue());
    }

    @Operation(summary = "断开当前用户的 SSE 连接")
    @GetMapping("/disconnect")
    public ResponseDTO<Boolean> disconnect(@RequestParam String clientId,
                                           @RequestParam(defaultValue = "default") String channel) {
        Long userId = SmartRequestUtil.getRequestUserId();
        return ResponseDTO.ok(sseConnectionManager.disconnect(channel, clientId, userId));
    }
}
