package com.yys.service.radis;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

// Redis计数器服务实现类
@Service
public class RadisServiceimpl implements RadisService {

    // 注入Redis模板，用于操作Redis数据库
    @Autowired
    private StringRedisTemplate redisTemplate;

    @Override
    public void setWarningTableId(String uuId, String Id) {
        redisTemplate.opsForValue().set(uuId, Id);
    }

    @Override
    public String getWarningTableId(String uuId) {
        return redisTemplate.opsForValue().get(uuId);
    }

    @Override
    public boolean deleteWarningTableId(String uuId) {
        return redisTemplate.delete(uuId);
    }

}

