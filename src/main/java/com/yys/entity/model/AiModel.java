package com.yys.entity.model;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 模型实体类
 * 对应表：ai_model
 */
@Data
@TableName("ai_model")
public class AiModel {

    /**
     * 模型id，主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 模型标识符
     */
    @TableField("model")
    private String model;

    /**
     * 模型名称
     */
    @TableField("model_name")
    private String modelName;

    /**
     * 模型来源
     */
    @TableField("model_source")
    private Integer modelSource;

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

    /**
     * 模型版本
     */
    @TableField("model_version")
    private String modelVersion;
}