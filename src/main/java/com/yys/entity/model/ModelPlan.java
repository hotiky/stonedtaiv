package com.yys.entity.model;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

/**
 * 模型方案实体类
 * 对应表：model_plan
 */
@Data
@TableName("model_plan")
public class ModelPlan {

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 模型id
     */
    @TableField("model_id")
    private Integer modelId;

    /**
     * 模型名称
     */
    @TableField("model_name")
    private String modelName;

    /**
     * 模型描述
     */
    @TableField("model_explain")
    private String modelExplain;

    /**
     * 概念图
     */
    @TableField("imgs")
    private String imgs;

    /**
     * 缩略图
     */
    @TableField("img_detail")
    private String imgDetail;

    /**
     * 测试图
     */
    @TableField("img_test")
    private String imgTest;

    /**
     * 测试结果
     */
    @TableField("test_result")
    private String testResult;

    /**
     * 应用场景标签
     */
    @TableField("scene")
    private String scene;
}