package com.yys.config;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yys.entity.user.AiUser;
import com.yys.security.CustomUserDetails;
import com.yys.service.security.CustomUserDetailsService;
import com.yys.service.security.JwtService;
import com.yys.service.user.AiUserService;
import com.yys.util.ResponseUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
public class JwtRequestFilter extends OncePerRequestFilter {

    @Autowired
    private JwtService jwtService;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Autowired
    private AiUserService apiClientService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // 检查是否有 secret-id 和 secret-key
        String secretId = request.getHeader("secret-id");
        String secretKey = request.getHeader("secret-key");

        if (secretId != null && secretKey != null) {
            AiUser apiClient = validateSecret(secretId, secretKey);

            if (apiClient != null) {
                // 验证成功，设置认证信息
                CustomUserDetails userDetails = (CustomUserDetails) userDetailsService.loadUserByapiClient(apiClient);
                UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                request.setAttribute("Authorization", "Bearer dummy-token");

                // 继续过滤链
                filterChain.doFilter(request, response);
                return;
            } else {
                // 验证失败，返回 401 Unauthorized
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid secret-id or secret-key");
                return;
            }
        }

        // 处理 JWT 验证
        final String authorizationHeader = request.getHeader("Authorization");
        String username = null;
        String jwt = null;

        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            jwt = authorizationHeader.substring(7);
            username = jwtService.extractUsername(jwt);
        }


        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            CustomUserDetails userDetails = (CustomUserDetails) this.userDetailsService.loadUserByUsername(username);

            if (jwtService.validateToken(jwt, userDetails) && redisTemplate.hasKey(jwt)) {
                UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            }
        }

        // 继续过滤链
        filterChain.doFilter(request, response);
    }


    private AiUser validateSecret(String secretId, String secretKey) {
        // 根据 secretId 查询密钥信息
        AiUser apiClient = apiClientService.getOne(new QueryWrapper<AiUser>().eq("secret_id", secretId));

        // 如果找不到对应的 secretId 或者状态不是 ACTIVE，则验证失败
        if (apiClient == null || !"ACTIVE".equals(apiClient.getSecretStatus())) {
            return null;
        }

        if (!apiClient.getSecretKey().equals(secretKey)){
            return null;
        }

        // 验证 secretKey 是否匹配
        return apiClient;
    }
}