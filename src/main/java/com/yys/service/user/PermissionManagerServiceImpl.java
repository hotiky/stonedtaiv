package com.yys.service.user;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yys.entity.user.PermissionManager;
import com.yys.mapper.user.PermissionManagerMapper;
import org.springframework.stereotype.Service;

/**
 * 权限管理服务实现类
 */
@Service
public class PermissionManagerServiceImpl extends ServiceImpl<PermissionManagerMapper, PermissionManager> implements PermissionManagerService {
}