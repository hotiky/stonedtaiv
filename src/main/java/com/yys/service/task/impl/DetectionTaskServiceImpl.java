package com.yys.service.task.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yys.entity.result.Result;
import com.yys.entity.task.DetectionTask;
import com.yys.mapper.task.DetectionTaskMapper;
import com.yys.service.task.DetectionTaskService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 检测任务服务实现类
 */
@Service
public class DetectionTaskServiceImpl extends ServiceImpl<DetectionTaskMapper, DetectionTask> implements DetectionTaskService {

    @Override
    public DetectionTask selectDetectionByTaskId(String taskId) {
        QueryWrapper<DetectionTask> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("task_id",taskId);
        return this.getOne(queryWrapper);
    }
    
    @Override
    public List<DetectionTask> getDetectionTasks(String taskName, String alertLevel, LocalDateTime startTime, LocalDateTime endTime, int pageNum, int pageSize) {
        LambdaQueryWrapper<DetectionTask> queryWrapper = new LambdaQueryWrapper<>();
        
        // 任务名称模糊查询
        if (taskName != null && !taskName.isEmpty()) {
            queryWrapper.like(DetectionTask::getTaskName, taskName);
        }
        
        // 告警级别精确查询
        if (alertLevel != null && !alertLevel.isEmpty()) {
            queryWrapper.eq(DetectionTask::getAlertLevel, alertLevel);
        }
        
        // 时间范围查询
        if (startTime != null) {
            queryWrapper.ge(DetectionTask::getCreateTime, startTime);
        }
        
        if (endTime != null) {
            queryWrapper.le(DetectionTask::getCreateTime, endTime);
        }
        
        // 分页查询
        queryWrapper.last("LIMIT " + pageNum + ", " + pageSize);
        
        return this.list(queryWrapper);
    }
    
    @Override
    public boolean selectDetectionTaskStatus(String id) {
        DetectionTask detectionTask = this.getById(id);

        if (detectionTask == null) {
            return false;
        }

        if (detectionTask.getStatus() == 1) {
            return false;
        }
        return true;
    }


    @Override
    public DetectionTask selectDetectiontask(String id) {
        // 使用关联查询方法，同时获取摄像头的videoStreaming和zlmUrl信息
        return this.baseMapper.selectDetectionTaskWithCameraInfo(id);
    }
}