package com.yys.util;

import com.alibaba.fastjson2.JSON;
import com.yys.entity.result.Result;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class ResponseUtil {
    public static void writeJson(HttpServletResponse response, int status, String msg) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        Result result = Result.success(status, msg, 0, null);
        response.getWriter().write(JSON.toJSONString(result));
    }
}