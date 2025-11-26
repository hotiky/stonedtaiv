package com.yys.security;

import com.alibaba.fastjson2.JSON;
import com.yys.entity.result.Result;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
public class CustomTimeVerification implements AccessDeniedHandler {


    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {

        response.setStatus(HttpServletResponse.SC_NOT_ACCEPTABLE);
        response.setContentType("application/json;charset=UTF-8");

        // 创建自定义的错误响应对象
        Result result = Result.success(HttpServletResponse.SC_NOT_ACCEPTABLE,
                "用户已过期，请联系管理员",
                0,
                null);

        // 使用Fastjson将对象转换为JSON字符串
        String json = JSON.toJSONString(result);

        // 输出JSON字符串
        response.getWriter().write(json);
    }
}
