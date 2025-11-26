package com.yys.security;



import com.yys.service.security.JwtService;
import com.yys.service.user.AiUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;

@Component
public class SecurityMSG {

    @Autowired
    private JwtService jwtService;

    @Autowired
    private AiUserService apiClientService;

    public Integer getUserId(HttpServletRequest request) {

        Integer userId= null;

        // 检查是否有 secret-id 和 secret-key
        String secretId = request.getHeader("secret-id");
        String secretKey = request.getHeader("secret-key");
        String token = request.getHeader("Authorization");

        if (secretId != null && secretKey != null) {
            return apiClientService.getUserId(secretId,secretKey);
        }else if (token != null){
            String jwt = token.substring(7);
            userId = Integer.valueOf(jwtService.extractUserId(jwt));
            if (userId == null){
                return null;
            }else {
                return userId;
            }
        }else {
            return null;
        }
    }

}
