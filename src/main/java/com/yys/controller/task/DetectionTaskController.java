package com.yys.controller.task;


import com.alibaba.fastjson2.JSON;
import com.yys.entity.result.Result;
import com.yys.entity.task.DetectionTask;
import com.yys.service.task.DetectionTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/createdetectiontask")
@CrossOrigin
public class DetectionTaskController {

    @Autowired
    private DetectionTaskService detectionTaskService;

    @GetMapping("/gettasklist")
    public String getDetectionTasks(
            @RequestParam(value = "taskName", required = false) String taskName,
            @RequestParam(value = "alertLevel", required = false) String alertLevel,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "5") int pageSize) {
        if ("全部".equals(alertLevel)) {
            alertLevel = null;
        }

        pageNum=(pageNum-1)*pageSize;

        List<DetectionTask> detectionTaskList = detectionTaskService.getDetectionTasks(taskName, alertLevel, startTime, endTime, pageNum,pageSize);
        if (detectionTaskList != null){
            return JSON.toJSONString(Result.success(200, "查询成功！", detectionTaskList.size(), detectionTaskList));
        }
        return JSON.toJSONString(Result.success(500, "查询失败！", 0, null));
    }



    @GetMapping("/deletetask")
    public String deleteDetectionTask(@RequestParam(value = "Id", required = false) String Id) {
        boolean i = detectionTaskService.selectDetectionTaskStatus(Id);
        if (!i) {
            return JSON.toJSONString(Result.success(500,"该任务正在运行，无法删除！",0,null));
        }
        boolean result = detectionTaskService.removeById(Id);
        if (result){
            return JSON.toJSONString(Result.success(200,"删除成功！",1,null));
        }
        return JSON.toJSONString(Result.success(500,"删除失败！",0,null));
    }

    @GetMapping("/getDetectionTask")
    public String getDetectionTask(String Id){
        DetectionTask task = detectionTaskService.selectDetectiontask(Id);
        if (task != null) {
            return JSON.toJSONString(Result.success("查询成功", 1, task));
        } else {
            return JSON.toJSONString(Result.error(404, "未找到对应的任务", 0, null));
        }
    }
}

