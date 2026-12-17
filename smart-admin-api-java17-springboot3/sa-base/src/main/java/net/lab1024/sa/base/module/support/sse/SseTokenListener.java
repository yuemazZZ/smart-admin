package net.lab1024.sa.base.module.support.sse;

import cn.dev33.satoken.listener.SaTokenListenerForSimple;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Sa-Token 事件监听：退出登录、踢下线、顶号、账号禁用时同步关闭对应 SSE 连接
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Slf4j
@Component
public class SseTokenListener extends SaTokenListenerForSimple {

    @Resource
    private SseConnectionManager sseConnectionManager;

    @Override
    public void doLogout(String loginType, Object loginId, String tokenValue) {
        closeByToken(tokenValue, "退出登录");
    }

    @Override
    public void doKickout(String loginType, Object loginId, String tokenValue) {
        closeByToken(tokenValue, "被踢下线");
    }

    @Override
    public void doReplaced(String loginType, Object loginId, String tokenValue) {
        closeByToken(tokenValue, "被顶下线");
    }

    @Override
    public void doDisable(String loginType, Object loginId, String tokenValue, int service, long time) {
        closeByToken(tokenValue, "账号被禁用");
    }

    private void closeByToken(String tokenValue, String reason) {
        int count = sseConnectionManager.disconnectByToken(tokenValue);
        if (count > 0) {
            log.info("Sa-Token {}，同步关闭 SSE 连接 {} 个", reason, count);
        }
    }
}
