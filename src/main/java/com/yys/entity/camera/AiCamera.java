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
@TableName("ai_camera")
@AllArgsConstructor
@NoArgsConstructor
public class AiCamera {

    @TableId(type = IdType.AUTO)
    private Integer id;

    @TableField("camera_id")
    private String cameraId;

    @TableField("camera_location")
    private String cameraLocation;

    @TableField("camera_group")
    private Integer cameraGroup;

    @TableField("camera_width")
    private Integer cameraWidth;

    @TableField("camera_height")
    private Integer cameraHeight;

    @TableField("video_scale")
    private Double videoScale;

    @TableField("video_rate")
    private Integer videoRate;

    @TableField("camera_protocol")
    private String cameraProtocol;

    @TableField("camera_status")
    private Integer cameraStatus;

    @TableField("working_time")
    private String workingTime;

    @TableField("create_time")
    private String createTime;

    @TableField("video_streaming")
    private String videoStreaming;

    @TableField("type_input")
    private Integer typeInput;

    @TableField("camera_img")
    private String cameraImg;

    @TableField("zlm_id")
    private Integer zlmId;

    @TableField("zlm_url")
    private String zlmUrl;
}