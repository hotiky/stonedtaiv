package com.yys.controller.user;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yys.context.UserContextHolder;
import com.yys.entity.result.Result;
import com.yys.entity.user.AiUser;
import com.yys.service.security.JwtService;
import com.yys.service.user.AiUserService;
import io.jsonwebtoken.ExpiredJwtException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@CrossOrigin
@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private JwtService jwtService;

    @Autowired
    private AiUserService userService;

    @Autowired
    private StringRedisTemplate redisTemplate;
    /**
     * 登录接口
     * 用户通过用户名和密码进行登录，验证通过后生成JWT Token，并将用户信息存入Redis。
     * @param requestBody 包含用户名和密码的用户对象
     * @return 返回JSON格式的登录结果，包括成功或失败信息以及Token
     */
    @PostMapping("/login")
    public String login(@RequestBody Map<String, Object> requestBody) {

        String userName = (String) requestBody.get("userName");

        String passWord = (String) requestBody.get("passWord");

        boolean hasUser = userService.hasUser(userName);
        if (!hasUser){
            return JSON.toJSONString(Result.success(500,"用户不存在",0,"用户不存在"));
        }

        AiUser loginUser = new AiUser();
        loginUser.setUserName(userName);
        loginUser.setUserPwd(passWord);
        // 登录逻辑
        AiUser user = userService.login(loginUser);

        if (user == null){
            return JSON.toJSONString(Result.success(500,"用户名或密码错误",0,"用户名或密码错误"));
        }


        if (user.getUserStatus().equals("INACTIVE")){
            return JSON.toJSONString(Result.error(500,"用户被禁用",1,"用户被禁用"));

        }

        user.setLoginNumber(user.getLoginNumber() + 1);
        user.setLoginTime(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        userService.updateById(user);

        String token = jwtService.generateToken(user);
        user.setToken(token);

        user.setUserPwd(null);

        redisTemplate.opsForValue().set(token, user.getUserName(), 1, TimeUnit.DAYS);
        return JSON.toJSONString(Result.success("登陆成功",1,user));
    }

    /**
     * 登出接口
     * 通过Token从Redis中删除用户信息，完成登出操作。
     * @param token 用户的JWT Token
     * @return 返回JSON格式的登出结果，包括成功或失败信息
     */
    @PostMapping("/logout")
    public String logout(@RequestHeader("Authorization") String token) {
        if (token == null || token.isEmpty()) {
            return JSON.toJSONString(Result.error(500,"未提供Token",0,null));
        }
        String jwt = token.substring(7);
        // 检查Token是否存在于Redis中
        Boolean hasToken = redisTemplate.hasKey(jwt);
        if (Boolean.TRUE.equals(hasToken)) {
            // 删除Token
            redisTemplate.delete(jwt);
            return JSON.toJSONString(Result.success("登出成功",0,null));
        } else {
            return JSON.toJSONString(Result.error(500,"无效的Token",0,null));
        }
    }
    /**
     * 修改密码接口
     * 用户通过旧密码验证后，修改为新密码，并更新数据库中的密码信息，同时删除Redis中的Token。
     * @param token 用户的JWT Token
     * @param oldPassword 旧密码
     * @param newPassword 新密码
     * @return 返回JSON格式的修改密码结果，包括成功或失败信息
     */
    @GetMapping("/changePassword")
    public String changePassword(@RequestHeader("Authorization") String token,
                                 @RequestParam(value = "userId", required = false) Integer userId,
                                 @RequestParam(value = "oldPassword", required = false) String oldPassword,
                                 @RequestParam(value = "newPassword", required = false) String newPassword) {
        // 参数校验
        if (StringUtils.isEmpty(token)) {
            return errorResponse("Token不能为空");
        }

        try {
            // 提取JWT
            String jwt = token.substring(7);

            // 判断是否是管理员操作
            boolean isAdmin = userId == null;

            // 如果是管理员操作，需要验证旧密码
            if (isAdmin) {
                String tokenOldPassword = jwtService.extractuserPwd(jwt);
                userId = Integer.valueOf(jwtService.extractUserId(jwt));

                if (!StringUtils.equals(tokenOldPassword, oldPassword)) {
                    return errorResponse("旧密码不正确");
                }
            }

            // 验证新密码是否合法
            if (StringUtils.isEmpty(newPassword) || newPassword.length() < 6) {
                return errorResponse("新密码必须至少6位");
            }

            // 更新密码
            AiUser user = new AiUser();
            user.setUserId(userId);
            user.setUserPwd(newPassword);

            if (!userService.updateById(user)) {
                return errorResponse("修改密码失败");
            }

            // 如果是管理员操作，删除Redis中的token
            if (isAdmin) {
                redisTemplate.delete(jwt);
            }

            return successResponse("密码修改成功，请重新登录");
        } catch (ExpiredJwtException e) {
            return errorResponse("Token已过期，请重新登录");
        } catch (Exception e) {
            return errorResponse("修改密码失败：" + e.getMessage());
        }
    }

    private String errorResponse(String message) {
        return JSON.toJSONString(Result.error(500, message, 0, null));
    }

    private String successResponse(String message) {
        return JSON.toJSONString(Result.success(message, 0, null));
    }

    /**
     * 获取用户密钥接口
     * 通过Token获取用户ID，查询并返回用户的密钥信息。
     * @param token 用户的JWT Token
     * @return 返回JSON格式的密钥信息，包括成功或失败信息
     */
    @GetMapping("/getUserSecretKey")
    public String getUserSecretKey(@RequestHeader("Authorization") String token){
        String jwt = token.substring(7);

        try {
            // 解析 token
            String userId = jwtService.extractUserId(jwt);
            QueryWrapper<AiUser> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("id",userId);
            AiUser apiClient =userService.getOne(queryWrapper);

            return JSON.toJSONString(Result.success("获取密钥成功",1,apiClient));

        } catch (ExpiredJwtException e) {
            return JSON.toJSONString(Result.success(500,"Token已过期，请重新登录",0,null));
        } catch (Exception e) {
            return JSON.toJSONString(Result.success(500,"获取密钥失败：" + e.getMessage(),0,"获取密钥失败：" + e.getMessage()));
        }
    }

    /**
     * 获取用户角色接口
     * 通过Token获取用户ID，查询并返回用户的角色信息。
     * @param token 用户的JWT Token
     * @return 返回JSON格式的角色信息，包括成功或失败信息
     */
    @GetMapping("/getUserRule")
    public String getUserRule(@RequestHeader("Authorization") String token){
        String jwt = token.substring(7);

        try {
            // 解析 token
            String userId = jwtService.extractUserId(jwt);

            return JSON.toJSONString(Result.success("获取角色成功",1,userId));

        } catch (ExpiredJwtException e) {
            return JSON.toJSONString(Result.success(500,"Token已过期，请重新登录",0,null));
        } catch (Exception e) {
            return JSON.toJSONString(Result.success(500,"获取角色失败：" + e.getMessage(),0,"获取角色失败：" + e.getMessage()));
        }
    }

    @GetMapping("/queryById")
    public String queryById(@RequestParam("id") Integer id) {
        AiUser user = userService.getById(id);
        if (user == null) {
            return JSON.toJSONString(Result.success(500,"用户不存在",0,null));
        }

        AiUser result = userService.login(user);

        return JSON.toJSONString(Result.success("查询用户成功",1,result));
    }

    @GetMapping("getUserInfo")
    public Result getUserInfo() {
        Integer userId = UserContextHolder.get().getUserId();
        try {
            QueryWrapper<AiUser> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("user_id", userId);
            AiUser apiClient = userService.getOne(queryWrapper);
            
            if (apiClient == null) {
                return Result.error(500, "用户不存在", 0, null);
            }

            return Result.success("获取用户信息成功", 1, apiClient);

        } catch (ExpiredJwtException e) {
            return Result.error(500, "Token已过期，请重新登录", 0, null);
        } catch (Exception e) {
            return Result.error(500, "获取用户信息失败：" + e.getMessage(), 0, "获取用户信息失败：" + e.getMessage());
        }
    }

}
