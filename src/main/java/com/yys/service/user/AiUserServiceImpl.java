package com.yys.service.user;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yys.entity.user.AiUser;
import com.yys.mapper.user.AiUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AiUserServiceImpl extends ServiceImpl<AiUserMapper, AiUser> implements AiUserService {

    @Autowired
    private AiUserMapper aiUserMapper;

    @Override
    public Integer getUserId(String secretId, String secretKey) {
        QueryWrapper<AiUser> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("secret_id",secretId);
        queryWrapper.eq("secret_key",secretKey);
        AiUser apiClient = baseMapper.selectOne(queryWrapper);
        if (apiClient != null){
            return apiClient.getUserId();
        }
        return null;
    }

    @Override
    public boolean hasUser(String userName) {
        return aiUserMapper.selectCount(new QueryWrapper<AiUser>().eq("user_name", userName)) > 0;
    }

    @Override
    public AiUser login(AiUser user) {

        QueryWrapper<AiUser> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_name",user.getUserName());
        queryWrapper.eq("user_pwd",user.getUserPwd());
        queryWrapper.eq("user_status","ACTIVE");

        AiUser loginuser = aiUserMapper.selectOne(queryWrapper);
        if (loginuser != null){
            return loginuser;
        }
        return null;
    }
}