package net.lab1024.sa.admin.interceptor;

import net.lab1024.sa.admin.module.system.login.domain.RequestEmployee;
import net.lab1024.sa.base.common.enumeration.UserTypeEnum;
import org.springframework.stereotype.Component;

/**
 * 客户端接口拦截器（/client/**）
 * <p>
 * 后台用户与散户均可访问客户端接口；散户仍由后台接口拦截器拒绝。
 *
 * @Author 1024创新实验室
 * @Date 2026-12-17
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Component
public class ClientInterceptor extends AbstractLoginInterceptor {

    @Override
    protected boolean isUserTypeAllowed(RequestEmployee requestEmployee) {
        return UserTypeEnum.ADMIN_EMPLOYEE == requestEmployee.getUserType()
                || UserTypeEnum.CLIENT == requestEmployee.getUserType();
    }
}
