package net.lab1024.sa.admin.config;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.strategy.SaAnnotationStrategy;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import net.lab1024.sa.admin.interceptor.SmartSaInterceptor;
import net.lab1024.sa.admin.module.system.login.domain.RequestEmployee;
import net.lab1024.sa.admin.module.system.login.service.LoginService;
import net.lab1024.sa.base.common.annoation.NoNeedLogin;
import net.lab1024.sa.base.common.enumeration.UserTypeEnum;
import net.lab1024.sa.base.common.util.SmartRequestUtil;
import net.lab1024.sa.base.config.SseProperties;
import net.lab1024.sa.base.config.SwaggerConfig;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.config.annotation.AsyncSupportConfigurer;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.lang.reflect.Method;

/**
 * Web 相关配置：Sa-Token 统一认证拦截与静态资源映射
 *
 * @Author 1024创新实验室-主任: 卓大
 * @Date 2021-09-02 20:21:10
 * @Wechat zhuoda1024
 * @Email lab1024@163.com
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Configuration
public class MvcConfig implements WebMvcConfigurer {

    @Resource
    private LoginService loginService;

    @Resource(name = "applicationTaskExecutor")
    private AsyncTaskExecutor applicationTaskExecutor;

    @Resource
    private SseProperties sseProperties;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        /*
         * 统一使用 Sa-Token 的 SaInterceptor：
         * 1. 注解鉴权（@SaCheckPermission 等）由 SaInterceptor 自动处理；
         * 2. 路由鉴权使用 SaRouter 区分后台接口与 /client/** 客户端接口；
         * 3. 登录与用户类型校验通过后，再把当前用户写入 SmartRequestUtil 上下文。
         */
        SaInterceptor saInterceptor = new SmartSaInterceptor(handler -> {
            if (!(handler instanceof HandlerMethod)) {
                return;
            }
            HttpServletRequest request = currentRequest();
            RequestEmployee requestEmployee = loadRequestEmployee(request);
            Method method = ((HandlerMethod) handler).getMethod();

            // 免登录接口：@NoNeedLogin 或 Sa-Token 的 @SaIgnore
            if (method.isAnnotationPresent(NoNeedLogin.class)
                    || SaAnnotationStrategy.instance.isAnnotationPresent.apply(method, SaIgnore.class)) {
                if (requestEmployee != null) {
                    StpUtil.updateLastActiveToNow();
                }
                SmartRequestUtil.setRequestUser(requestEmployee);
                return;
            }

            if (requestEmployee == null) {
                // 无 Token 或 Token 对应账号不存在：交给 Sa-Token 抛出标准未登录异常
                StpUtil.checkLogin();
                throw new cn.dev33.satoken.exception.SaTokenException(11012, "登录状态无效");
            }

            if (SaRouter.isMatch("/client/**", SaHolder.getRequest().getRequestPath())) {
                // 客户端接口：后台用户与散户均可访问
                if (requestEmployee.getUserType() != UserTypeEnum.ADMIN_EMPLOYEE
                        && requestEmployee.getUserType() != UserTypeEnum.CLIENT) {
                    throw new NotPermissionException("client");
                }
            } else {
                // 后台接口：仅后台用户可访问
                SaRouter.match("/**")
                        .notMatch(SwaggerConfig.SWAGGER_WHITELIST)
                        .notMatch("/client/**")
                        .check(r -> {
                            if (requestEmployee.getUserType() != UserTypeEnum.ADMIN_EMPLOYEE) {
                                throw new NotPermissionException("admin");
                            }
                        });
            }

            StpUtil.updateLastActiveToNow();
            SmartRequestUtil.setRequestUser(requestEmployee);
        });
        registry.addInterceptor(saInterceptor)
                .excludePathPatterns(SwaggerConfig.SWAGGER_WHITELIST)
                .addPathPatterns("/**");
    }

    private RequestEmployee loadRequestEmployee(HttpServletRequest request) {
        String tokenValue = StpUtil.getTokenValue();
        String loginId = (String) StpUtil.getLoginIdByToken(tokenValue);
        return loginService.getLoginEmployee(loginId, request);
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes == null ? null : attributes.getRequest();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("doc.html").addResourceLocations("classpath:/META-INF/resources/");
        registry.addResourceHandler("/webjars/**").addResourceLocations("classpath:/META-INF/resources/webjars/");
    }

    /**
     * Spring MVC 异步支持：SSE / 异步请求使用 Spring Boot 自动配置的线程池
     */
    @Override
    public void configureAsyncSupport(AsyncSupportConfigurer configurer) {
        configurer.setTaskExecutor(applicationTaskExecutor);
        if (sseProperties.getTimeout() != null) {
            configurer.setDefaultTimeout(sseProperties.getTimeout().toMillis());
        }
    }

}
