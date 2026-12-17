package net.lab1024.sa.admin.module.business.mqdemo.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import net.lab1024.sa.admin.module.business.mqdemo.producer.MqDemoProducer;
import net.lab1024.sa.base.common.domain.ResponseDTO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * RabbitMQ 示例接口
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Tag(name = "业务示例-RabbitMQ")
@RestController
@RequestMapping("/mqDemo")
public class MqDemoController {

    @Resource
    private MqDemoProducer mqDemoProducer;

    @Operation(summary = "发送普通消息（content 包含 fail 时模拟消费失败进入死信队列）")
    @PostMapping("/sendNormal")
    public ResponseDTO<String> sendNormal(@RequestParam String content) {
        return ResponseDTO.ok(mqDemoProducer.sendNormal(content));
    }

    @Operation(summary = "发送延迟消息（延迟 10 秒后消费，content 包含 fail 时模拟失败进入死信队列）")
    @PostMapping("/sendDelay")
    public ResponseDTO<String> sendDelay(@RequestParam String content) {
        return ResponseDTO.ok(mqDemoProducer.sendDelay(content));
    }
}
