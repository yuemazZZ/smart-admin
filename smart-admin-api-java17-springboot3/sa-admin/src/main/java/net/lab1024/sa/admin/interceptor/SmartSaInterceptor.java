package net.lab1024.sa.admin.interceptor;

import cn.dev33.satoken.fun.SaParamFunction;
import cn.dev33.satoken.interceptor.SaInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import net.lab1024.sa.base.common.util.SmartRequestUtil;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

/**
 * 在 Sa-Token 官方 SaInterceptor 基础上增加请求结束后的上下文清理
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
public class SmartSaInterceptor extends SaInterceptor implements AsyncHandlerInterceptor {

    public SmartSaInterceptor(SaParamFunction<Object> auth) {
        super(auth);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        SmartRequestUtil.remove();
    }

    @Override
    public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response, Object handler) {
        SmartRequestUtil.remove();
    }
}
