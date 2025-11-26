package com.yys.entity.user;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 权限管理实体类
 * 对应表：permission_manager
 */
@Data
@TableName("permission_manager")
public class PermissionManager {

    /**
     * 权限ID，主键
     */
    @TableId(value = "permission_id", type = IdType.AUTO)
    private Integer permissionId;

    /**
     * 菜单名称
     */
    @TableField("menu_name")
    private String menuName;

    /**
     * 菜单标识
     */
    @TableField("menu_key")
    private String menuKey;

    /**
     * 菜单级别
     */
    @TableField("menu_level")
    private String menuLevel;

    /**
     * 父菜单ID
     */
    @TableField("parent_id")
    private Integer parentId;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField("update_time")
    private LocalDateTime updateTime;
}