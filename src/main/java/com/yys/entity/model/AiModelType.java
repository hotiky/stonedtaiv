package com.yys.entity.model;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

/**
 * 模型类型实体类
 * 对应表：ai_model_type
 */
@Data
@TableName("ai_model_type")
public class AiModelType {

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 模型类型
     */
    @TableField("model_type")
    private String modelType;
}