package com.yys.entity.task;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 检测任务实体类
 * 对应表：detection_task
 */
@Data
@TableName("detection_task")
public class DetectionTask {

    /**
     * ID，主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 任务ID
     */
    @TableField("task_id")
    private String taskId;

    /**
     * 任务名称
     */
    @TableField("task_name")
    private String taskName;

    /**
     * 摄像头位置
     */
    @TableField("camera_position")
    private String cameraPosition;

    /**
     * 摄像头id
     */
    @TableField("camera_id")
    private Integer cameraId;

    /**
     * 算法模型
     */
    @TableField("algorithm_model")
    private String algorithmModel;

    /**
     * 任务描述
     */
    @TableField("task_description")
    private String taskDescription;

    /**
     * 任务优先级
     */
    @TableField("priority")
    private Integer priority;

    /**
     * 告警方式
     */
    @TableField("alert_method")
    private String alertMethod;

    /**
     * 告警严重程度
     */
    @TableField("alert_level")
    private String alertLevel;

    /**
     * 电子邮件地址
     */
    @TableField("notification_email")
    private String notificationEmail;

    /**
     * 触发告警的目标数量阈值
     */
    @TableField("target_count_threshold")
    private Integer targetCountThreshold;

    /**
     * 目标停留的最短时间，用于告警触发
     */
    @TableField("target_dwell_time")
    private Integer targetDwellTime;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 开始时间
     */
    @TableField("start_time")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @TableField("end_time")
    private LocalDateTime endTime;

    /**
     * 任务当前的状态
     */
    @TableField("status")
    private Integer status;

    /**
     * 任务标识
     */
    @TableField("task_tagging")
    private String taskTagging;

    /**
     * 多选模型id
     */
    @TableField("ids")
    private String ids;

    /**
     * 抽帧
     */
    @TableField("frame_select")
    private Integer frameSelect;

    /**
     * 
     */
    @TableField("frame_boxs")
    private String frameBoxs;

    /**
     * 目标数量
     */
    @TableField("target_number")
    private Integer targetNumber;

    /**
     * 抽帧间隔
     */
    @TableField("frame_interval")
    private Integer frameInterval;

    /**
     * 等待时间
     */
    @TableField("set_time")
    private Integer setTime;

    @TableField(exist = false)
    private String cameraGroupName;

    @TableField(exist = false)
    private String videoStreaming;

    @TableField(exist = false)
    private String zlmUrl;

    @TableField(exist = false)
    private Integer zlmId;

    @TableField(exist = false)
    private String modelName;
}