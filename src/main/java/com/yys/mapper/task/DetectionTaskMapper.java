package com.yys.mapper.task;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yys.entity.task.DetectionTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 检测任务Mapper接口
 */
@Mapper
public interface DetectionTaskMapper extends BaseMapper<DetectionTask> {
    
    /**
     * 根据任务ID查询检测任务，并关联查询摄像头信息
     * @param id 任务ID
     * @return 检测任务信息（包含摄像头的videoStreaming和zlmUrl）
     */
    DetectionTask selectDetectionTaskWithCameraInfo(@Param("id") String id);
}