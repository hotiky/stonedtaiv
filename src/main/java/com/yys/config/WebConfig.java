package com.yys.config;

import com.yys.context.UserContextHolder;
import com.yys.intercepor.UserContextInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.List;

/**
 * @author LYJ
 * @version 1.0
 * @date 2026/2/8
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Autowired
    private UserContextInterceptor userContextInterceptor;
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        List<String> excludePaths = new ArrayList<>();
        
        // 不需要认证的路径
        excludePaths.add("/user/login");
        excludePaths.add("/user/register");
        excludePaths.add("/user/logout");
        excludePaths.add("/wechat/**");
        excludePaths.add("/ws/**");
        excludePaths.add("/screen/**");
        excludePaths.add("/training-img/**");
        
        // Swagger相关路径
        excludePaths.add("/swagger-ui/**");
        excludePaths.add("/v3/api-docs/**");
        excludePaths.add("/doc.html");
        
        // 静态资源
        excludePaths.add("/static/**");
        excludePaths.add("/webjars/**");
        
        // 健康检查
        excludePaths.add("/actuator/**");
        
        registry.addInterceptor(userContextInterceptor)
                .excludePathPatterns(excludePaths)
                .order(1); // 设置拦截器执行顺序
    }
}
