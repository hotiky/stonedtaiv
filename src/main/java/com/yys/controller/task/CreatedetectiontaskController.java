package com.yys.controller.task;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;

import com.yys.entity.camera.AiCamera;
import com.yys.entity.model.AiModel;
import com.yys.entity.result.Result;
import com.yys.entity.task.DetectionTask;
import com.yys.service.camera.AiCameraService;
import com.yys.service.model.AiModelService;
import com.yys.service.stream.StreamService;
import com.yys.service.task.CreatedetectiontaskService;
import com.yys.service.task.DetectionTaskService;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 检测任务控制器
 * 处理检测任务的创建、修改、启动和停止等操作
 */
@RestController
@RequestMapping("/createdetectiontask")
@CrossOrigin
@Slf4j
public class CreatedetectiontaskController {

    @Autowired
    private CreatedetectiontaskService createdetectiontaskService;

    @Autowired
    private DetectionTaskService detectionTaskService;

    @Autowired
    private AiCameraService aiCameraService;

    @Autowired
    private AiModelService aiModelService;

    @Autowired
    private StreamService streamService;

    @Value("${media.ip}")
    private String zlmip;

    @Value("${media.http-port}")
    private String zlmport;

    @Value("${media.http-nginx}")
    private String zlmnginx;

    /**
     * 插入新的检测任务
     * @param detectionTask 检测任务对象
     * @return 创建结果
     */
    @RequestMapping("/insertDetectiontask")
    public String insertDetectiontask(@RequestBody DetectionTask detectionTask) {

        return waitstartDetectiontask(detectionTask);
    }

    /**
     * 更新检测任务
     * @param detectionTask 检测任务对象
     * @return 更新结果
     */
    @RequestMapping("/updateDetectiontask")
    private String updateDetectiontask(@RequestBody DetectionTask detectionTask) {
        // 检查任务状态，只有停止状态的任务才能修改
        boolean i=detectionTaskService.selectDetectionTaskStatus(String.valueOf(detectionTask.getId()));
        if (!i){
            return JSON.toJSONString(Result.success(500,"任务未停止，请先停止任务再修改",1,null));
        }
        // 状态为0表示任务可修改
        if(detectionTask.getStatus() == 0){
            return toupdateDetectiontask(detectionTask);
        }else {
            return JSON.toJSONString(Result.success(500,"任务创建失败",1,null));
        }
    }


    /**
     * 查询所有AI模型
     * @return AI模型列表
     */
    @RequestMapping("/selectAimodels")
    public String selectAimodels() {
        List<AiModel> list = createdetectiontaskService.selectAimodels();
        if (list != null) {
            return JSON.toJSONString(Result.success("获取成功",list.size(),list));
        }
        return JSON.toJSONString(Result.success("获取失败",0,list));
    }

    /**
     * 启动视频流检测任务
     * @param Id 任务ID
     * @return 启动结果
     */
    @RequestMapping("/startvideostream")
    public String starttvideostream(String Id) {
        DetectionTask detectionTask = detectionTaskService.getById(Id); // 根据ID获取任务信息
        
        // 添加空值检查
        if (detectionTask == null) {
            return JSON.toJSONString(Result.error(500, "未找到对应的任务记录", 0, null));
        }
        
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        // 读取数据库，获取摄像头信息
        Integer cameraId = detectionTask.getCameraId();
        AiCamera camera = aiCameraService.getById(cameraId);

        Integer width = camera.getCameraWidth(); // 摄像头宽度
        Integer height = camera.getCameraHeight(); // 摄像头高度
        Integer camerafps = camera.getVideoRate(); // 摄像头帧率
        Integer fps = 0;
        if (detectionTask.getSetTime() != null) {
            fps = camerafps * detectionTask.getSetTime(); // 计算任务的帧率
        }

        // 检查必要字段
        if (detectionTask.getFrameBoxs() == null || detectionTask.getFrameBoxs().isEmpty()) {
            return JSON.toJSONString(Result.error(500, "任务框选区域信息为空", 0, null));
        }
        
        if (camera.getVideoStreaming() == null || camera.getVideoStreaming().isEmpty()) {
            return JSON.toJSONString(Result.error(500, "摄像头视频流地址为空", 0, null));
        }
        
        if (camera.getZlmUrl() == null || camera.getZlmUrl().isEmpty()) {
            return JSON.toJSONString(Result.error(500, "摄像头ZLM URL为空", 0, null));
        }

        // 转换框选区域坐标
        String box = transformCoordinates(detectionTask.getFrameBoxs(), width, height);

        // 获取摄像头的RTSP地址和ZLM URL
        String rtspUrl = camera.getVideoStreaming();
//        String[] rtspUrls = new String[1];
//        rtspUrls[0] = camera.getVideoStreaming();
//        String zlmUrl = getZlmUrl(camera.getZlmUrl());
        String zlmUrl = camera.getZlmUrl();

        // 获取任务关联的模型路径
        List<AiModel> list = aiModelService.selectModel(detectionTask.getIds());
        String[] labels = new String[list.size()];
        String modelName = "";
        for (int i = 0; i < list.size(); i++) {
            labels[i] =  list.get(i).getModel();
        }

        // 启动视频流检测任务
        DetectionTask task = detectionTaskService.getById(Integer.valueOf(Id));

        String taskTagging = streamService.startStream(rtspUrl, zlmUrl, labels, task.getTaskId(), detectionTask.getFrameSelect(), box, fps, detectionTask.getFrameInterval());

        // 解析返回的JSON字符串
        JSONObject jsonObject = new JSONObject(taskTagging);
        String threadName = jsonObject.getString("thread_name");

        detectionTask.setTaskTagging(threadName); // 设置任务的线程名称
        if (detectionTask.getTaskTagging() != null && detectionTask.getTaskTagging().length() > 0) {
            detectionTask.setStatus(1); // 设置任务状态为1（启动）
            detectionTask.setStartTime(LocalDateTime.now());
            detectionTask.setId(Integer.valueOf(Id));
            boolean success = detectionTaskService.updateById(detectionTask); // 更新任务信息
            if (success) {
                return JSON.toJSONString(Result.success("启动任务成功", 1, null)); // 启动成功
            }
        }
        return JSON.toJSONString(Result.success("启动任务失败", 0, null)); // 启动失败
    }

    /**
     * 停止视频流检测任务
     * @param Id 任务ID
     * @return 停止结果
     */
    @RequestMapping("/stopvideostream")
    public String stoptvideostream(String Id) {
        log.info("开始停止视频流任务，任务ID: {}", Id);
        
        // 参数验证
        if (Id == null || Id.trim().isEmpty()) {
            log.warn("任务ID为空");
            return JSON.toJSONString(Result.error(400, "任务ID不能为空", 0, null));
        }
        
        try {
            // 获取任务标记
            String taskTagging = createdetectiontaskService.selecttaskTagging(Id);
            log.info("获取到的任务标记: {}", taskTagging);
            
            // 验证任务标记是否存在
            if (taskTagging == null || taskTagging.trim().isEmpty()) {
                log.warn("任务ID {} 对应的任务标记为空，可能任务未启动或已停止", Id);
                return JSON.toJSONString(Result.error(400, "任务未启动或任务标记不存在", 0, null));
            }

            // 停止视频流
            String stopResult = streamService.stopStream(taskTagging);
            log.info("停止视频流服务返回结果: {}", stopResult);
            
            String endTime = getnowtime();
            // 更新任务状态为停止
            int updateResult = createdetectiontaskService.updateDetectiontask(Id, 0, endTime);
            if (updateResult > 0) {
                log.info("任务 {} 状态更新成功，停止时间: {}", Id, endTime);
                return JSON.toJSONString(Result.success("停止成功", 1, null));
            } else {
                log.warn("任务 {} 状态更新失败", Id);
                return JSON.toJSONString(Result.error(500, "任务状态更新失败", 0, null));
            }
        } catch (Exception e) {
            log.error("停止视频流任务失败，任务ID: {}", Id, e);
            return JSON.toJSONString(Result.error(500, "停止任务失败: " + e.getMessage(), 0, null));
        }
    }

    /**
     * 生成任务ID
     * @return 任务ID
     */
    private String generateCameraId() {
        String oldId = createdetectiontaskService.selectdtid();
        if (oldId == null || oldId.isEmpty()) {
            return "task-001";
        }

        String numericPart = oldId.replaceAll("[^0-9]", "");
        if (numericPart.isEmpty()) {
            return "task-001";
        }
        int newNumericPart = Integer.parseInt(numericPart) + 1;
        return String.format("task-%03d", newNumericPart);
    }

    /**
     * 等待并启动检测任务
     * @param detectionTask 检测任务对象
     * @return 启动结果
     */
    private String waitstartDetectiontask(DetectionTask detectionTask){
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        detectionTask.setCreateTime(LocalDateTime.now());

        JSONArray jsonArray = JSON.parseArray(detectionTask.getFrameBoxs());

        detectionTask.setFrameBoxs(jsonArray.toJSONString());

        detectionTask.setStatus(detectionTask.getStatus());

        detectionTask.setTaskId(generateCameraId());

        int i= createdetectiontaskService.insertDetectiontask(detectionTask);
        if (i>0){
            return JSON.toJSONString(Result.success("创建任务成功",1,null));
        }
        return JSON.toJSONString(Result.success("任务插入失败,进程已停止",0,null));
    }

    /**
     * 获取当前时间
     * @return 当前时间字符串
     */
    private String getnowtime(){
        LocalDateTime now = LocalDateTime.now();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SS");

        String formattedDateTime = now.format(formatter);
        return formattedDateTime;
    }

    /**
     * 更新检测任务
     * @param detectionTask 检测任务对象
     * @return 更新结果
     */
    //任务修改
    private String toupdateDetectiontask(DetectionTask detectionTask){

        JSONArray jsonArray = JSON.parseArray(detectionTask.getFrameBoxs());

        detectionTask.setFrameBoxs(jsonArray.toJSONString());

        int i =createdetectiontaskService.toupdateDetectiontask(detectionTask);
        if (i>0){
            return JSON.toJSONString(Result.success("修改成功",1,null));
        }
        return JSON.toJSONString(Result.success("修改失败",1,null));
    }
    
    /**
     * 转换坐标值
     * 将相对坐标转换为绝对坐标
     * @param dataStr 坐标数据字符串
     * @param width 宽度
     * @param height 高度
     * @return 转换后的坐标字符串
     */
    public static String transformCoordinates(String dataStr, int width, int height) {
        // 去掉字符串的外部括号并分割成矩形框的字符串数组
        dataStr = dataStr.replace("[[", "").replace("]]", "");
        String[] rectangles = dataStr.split("],\\[");

        // 用于存储结果
        List<String> transformedRectangles = new ArrayList<>();

        // 遍历每个矩形框
        for (String rect : rectangles) {
            // 分割矩形框的坐标并去掉多余的引号
            String[] values = rect.split(",");
            double x1 = Double.parseDouble(values[0].replace("\"", "")) * width;
            double y1 = Double.parseDouble(values[1].replace("\"", "")) * height;
            double x2 = Double.parseDouble(values[2].replace("\"", "")) * width;
            double y2 = Double.parseDouble(values[3].replace("\"", "")) * height;

            // 格式化为字符串并添加到结果列表
            transformedRectangles.add(String.format("[%.1f,%.1f,%.1f,%.1f]", x1, y1, x2, y2));
        }

        // 将结果拼接成字符串并返回
        return "[" + String.join(",", transformedRectangles) + "]";
    }

    /**
     * 获取ZLMediaKit URL
     * @param zlmNginxUrl Nginx URL
     * @return 完整的ZLM URL
     */
    private String getZlmUrl(String zlmNginxUrl){

        // 假设基础URL是固定的
        String baseUrl = "http://"+zlmip+":"+zlmport;

        // 找到第一个'/'的位置
        int firstSlashIndex = zlmNginxUrl.indexOf('/');

        // 找到第二个'/'的位置
        int secondSlashIndex = zlmNginxUrl.indexOf('/', firstSlashIndex + 1);

        // 从第二个'/'开始截取路径部分
        String path = zlmNginxUrl.substring(secondSlashIndex);

        // 构造完整的URL
        String fullUrl = baseUrl + path;

        return fullUrl;

    }


}