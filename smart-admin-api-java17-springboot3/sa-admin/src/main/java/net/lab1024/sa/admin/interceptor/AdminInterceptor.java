package net.lab1024.sa.admin.interceptor;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.dev33.satoken.strategy.SaAnnotationStrategy;
import net.lab1024.sa.admin.module.system.login.domain.RequestEmployee;
import net.lab1024.sa.base.common.enumeration.UserTypeEnum;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * 后台接口拦截器：仅允许后台用户访问，并执行 Sa-Token 权限校验
 *
 * @Author 1024创新实验室-主任: 卓大
 * @Date 2023/7/26 20:20:33
 * @Wechat zhuoda1024
 * @Email lab1024@163.com
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>，Since 2012
 */
@Component
public class AdminInterceptor extends AbstractLoginInterceptor {

    @Override
    protected boolean isUserTypeAllowed(RequestEmployee requestEmployee) {
        return UserTypeEnum.ADMIN_EMPLOYEE == requestEmployee.getUserType();
    }

    @Override
    protected boolean checkPermission(RequestEmployee requestEmployee, Method method) {
        if (SaAnnotationStrategy.instance.isAnnotationPresent.apply(method, SaIgnore.class)) {
            return true;
        }
        // 超级管理员不需要校验权限
        if (Boolean.TRUE.equals(requestEmployee.getAdministratorFlag())) {
            return true;
        }
        SaAnnotationStrategy.instance.checkMethodAnnotation.accept(method);
        return true;
    }
}
