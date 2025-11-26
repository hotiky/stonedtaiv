package com.yys.service.task;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yys.entity.task.DetectionTask;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 检测任务服务接口
 */
public interface DetectionTaskService extends IService<DetectionTask> {

    DetectionTask selectDetectionByTaskId(String taskId);
    
    List<DetectionTask> getDetectionTasks(String taskName, String alertLevel, LocalDateTime startTime, LocalDateTime endTime, int pageNum, int pageSize);

    boolean selectDetectionTaskStatus(String id);

    DetectionTask selectDetectiontask(String id);
}