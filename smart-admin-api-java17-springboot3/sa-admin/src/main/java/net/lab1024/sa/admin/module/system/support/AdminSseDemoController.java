package net.lab1024.sa.admin.module.system.support;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import net.lab1024.sa.base.common.controller.SupportBaseController;
import net.lab1024.sa.base.common.domain.ResponseDTO;
import net.lab1024.sa.base.module.support.sse.SseConnectionManager;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SSE 演示接口（后台用户使用）
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Tag(name = "业务支撑-SSE")
@RestController
public class AdminSseDemoController extends SupportBaseController {

    @Resource
    private SseConnectionManager sseConnectionManager;

    @Operation(summary = "查询 SSE 当前连接数")
    @GetMapping("/sse/stats")
    public ResponseDTO<Integer> stats() {
        return ResponseDTO.ok(sseConnectionManager.getConnectionCount());
    }

    @Operation(summary = "SSE 测试推送：传入 userId 推给用户，传入 channel 推给频道，都不传则广播")
    @PostMapping("/sse/send")
    public ResponseDTO<String> send(@RequestParam(required = false) Long userId,
                                    @RequestParam(required = false) String channel,
                                    @RequestParam(defaultValue = "message") String event,
                                    @RequestParam String content) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("content", content);
        data.put("time", LocalDateTime.now());

        if (userId != null) {
            sseConnectionManager.publishToUser(userId, event, data);
        } else if (StringUtils.isNotBlank(channel)) {
            sseConnectionManager.publishToChannel(channel, event, data);
        } else {
            sseConnectionManager.publishAll(event, data);
        }
        return ResponseDTO.okMsg("推送成功");
    }
}
