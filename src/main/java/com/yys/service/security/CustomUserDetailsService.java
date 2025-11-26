package com.yys.service.security;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yys.entity.user.AiUser;
import com.yys.security.CustomUserDetails;
import com.yys.service.user.AiUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private AiUserService userService;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        QueryWrapper<AiUser> usernameQuery = new QueryWrapper<>();
        usernameQuery.eq("user_name", username);
        AiUser user = userService.getOne(usernameQuery);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }

        return new CustomUserDetails(user);
    }

    public UserDetails loadUserByapiClient(AiUser apiClient){
        AiUser user = userService.getById(apiClient.getUserId());
            if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }

        return new CustomUserDetails(user);
    }


}
