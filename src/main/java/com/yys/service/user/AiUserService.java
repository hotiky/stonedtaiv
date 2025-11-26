package com.yys.service.user;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yys.entity.user.AiUser;

public interface AiUserService extends IService<AiUser> {

    Integer getUserId(String secretId, String secretKey);

    boolean hasUser(String userName);

    AiUser login(AiUser user);
    
}