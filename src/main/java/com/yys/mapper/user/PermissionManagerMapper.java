package com.yys.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yys.entity.user.PermissionManager;
import org.apache.ibatis.annotations.Mapper;

/**
 * 权限管理Mapper接口
 */
@Mapper
public interface PermissionManagerMapper extends BaseMapper<PermissionManager> {
}