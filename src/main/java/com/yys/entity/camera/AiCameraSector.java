package com.yys.entity.camera;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@TableName("ai_camera_sector")
@AllArgsConstructor
@NoArgsConstructor
public class AiCameraSector {
    /**
     * 分组ID
     */
    @TableId(type = IdType.AUTO)
    private Integer groupId;

    /**
     * 分组名称
     */
    @TableField("group_name")
    private String groupName;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private Date createTime;

    /**
     * 更新时间
     */
    @TableField("update_time")
    private Date updateTime;
}