package com.yys.mapper.task;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yys.entity.task.DetectionTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 检测任务Mapper接口
 */
@Mapper
public interface DetectionTaskMapper extends BaseMapper<DetectionTask> {
}