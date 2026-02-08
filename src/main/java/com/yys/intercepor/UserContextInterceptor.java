package com.yys.intercepor;

import com.yys.context.UserContext;
import com.yys.context.UserContextHolder;
import com.yys.entity.user.AiUser;
import com.yys.service.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * @author LYJ
 * @version 1.0
 * @date 2025/12/16
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserContextInterceptor implements HandlerInterceptor {

    private final JwtService jwtService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            AiUser aiUser = jwtService.extractUserDetails(token);
            UserContext userContext = UserContext.builder()
                    .userId(aiUser.getUserId())
                    .username(aiUser.getUserName())
                    .build();
            UserContextHolder.set(userContext);
            log.info("用户信息上下文set: {}", userContext);
        }
        return HandlerInterceptor.super.preHandle(request, response, handler);
    }
}
