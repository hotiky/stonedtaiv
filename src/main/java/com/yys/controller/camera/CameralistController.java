package com.yys.controller.camera;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yys.entity.camera.AiCamera;
import com.yys.entity.camera.AiCameraSector;
import com.yys.entity.result.Result;
import com.yys.entity.zlm.AiZlm;
import com.yys.service.camera.AiCameraSectorService;
import com.yys.service.camera.AiCameraService;
import com.yys.service.security.JwtService;
import com.yys.service.stream.StreamService;
import com.yys.service.user.AiUserService;
import com.yys.service.zlm.AiZlmService;
import com.yys.service.zlm.ZlmediakitService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/sterams")
@CrossOrigin
public class CameralistController {

    private static final Logger logger = LoggerFactory.getLogger(CameralistController.class);


    @Autowired
    private AiCameraService aiCameraService;

    @Autowired
    private AiCameraSectorService cameraSectorService;

    @Autowired
    private ZlmediakitService zlmediakitService;

    @Autowired
    private AiZlmService aiZlmService;

    /**
     * 获取摄像头列表
     * @param gId 分组ID，可选参数
     * @return 返回摄像头列表，以JSON格式封装
     */
    @GetMapping("/getvideolist")
    public String getCameralist(@RequestParam(value = "gId", required = false) Integer gId){

        // 查询摄像头列表
        List<AiCamera> aiCameras = aiCameraService.selectCameralist(gId);
        if (aiCameras != null){
            return JSON.toJSONString(Result.success("查询成功",1,aiCameras));
        }
        return JSON.toJSONString(Result.success("查询失败",0,null));
    }

    @GetMapping("/getCameralistGroup")
    public String getCameralistGroup(){

        // 查询摄像头位置信息
        Result result = cameraSectorService.selectCameralistGroupbyid();
        return JSON.toJSONString(result);
    }

    /**
     * 获取摄像头分组下的摄像头列表
     * @param groupId 分组id，可选参数
     * @param pageNum 当前页码，默认为1
     * @param pageSize 每页显示数量，默认为10
     * @return 返回分组下的摄像头列表，以JSON格式封装
     */
    @GetMapping("/getvideolistgroup")
    public String getCameralistGroup(
            @RequestParam(value = "groupId", required = false) Integer groupId,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        // 直接传递原始页码和页面大小，不在这里做转换
        // pageNum = (pageNum - 1) * pageSize;

        // 查询分组下的摄像头列表
        Page<AiCamera> aiCameras= cameraSectorService.selectCameralistGroup(groupId, pageNum, pageSize);
        if (aiCameras != null){
            return JSON.toJSONString(Result.success("查询成功", Math.toIntExact(aiCameras.getTotal()),aiCameras.getRecords()));
        }
        return JSON.toJSONString(Result.success("查询失败",0,null));
    }

    /**
     * 获取摄像头位置信息
     * @param token 令牌，用于从请求头中提取用户ID
     * @return 返回摄像头位置信息，以JSON格式封装
     */
    @RequestMapping("/location")
    public String getCameralistGroup(@RequestHeader("Authorization") String token){
        // 查询摄像头位置信息
        AiCamera result = cameraSectorService.selectLastCamera();
        if (result != null){
            return JSON.toJSONString(Result.success("查询成功",1,result));
        }
        return JSON.toJSONString(Result.success("查询失败",0,null));
    }

    /**
     * 删除摄像头
     * @param id 摄像头ID，可选参数
     * @return 返回删除摄像头的结果，以JSON格式封装
     */
    @GetMapping("/deleteCameraList")
    public String deleteCameraList(@RequestParam(value = "id", required = false) Integer id){
        // 调用服务删除摄像头
        boolean result = aiCameraService.removeById(id);

        if (result){
            // 删除成功，返回提示信息
            return JSON.toJSONString(Result.success("删除成功",1,null));
        }
        // 删除失败，返回提示信息
        return JSON.toJSONString(Result.success("删除失败",0,null));
    }

    /**
     * 添加摄像头
     * @param aiCamera 摄像头对象，包含摄像头相关信息
     * @return 返回添加摄像头的结果，以JSON格式封装
     */
    @PostMapping("/addCamera")
    @Transactional
    public String addCamera(@RequestBody AiCamera aiCamera) {
        // 检查摄像头点位是否已存在
        boolean cameraExists = aiCameraService.selectCameraExists(aiCamera.getCameraLocation());
        if (cameraExists) {
            return JSON.toJSONString(Result.success(302, "摄像机点位已存在", 0, null));
        }

        // 设置摄像头基本信息
        aiCamera.setCameraProtocol(getupagreement(aiCamera.getVideoStreaming()));
        aiCamera.setCameraId(generateCameraId());
        aiCamera.setWorkingTime(getnowtime());

        // 保存摄像头基本信息
        aiCameraService.save(aiCamera);
        boolean cameraSaved = false;
        AiZlm aiZlm = null;
        boolean zlmSaved = false;

        try {
            // 创建Zlm对象
            aiZlm = new AiZlm()
                    .setZlmApp(aiCamera.getCameraId())
                    .setVideoStream(aiCamera.getVideoStreaming())
                    .setZlmStream(generateFourCharUUID());

            // 在ZLMediaKit中添加视频流
            aiZlm = zlmediakitService.addVideo(aiZlm);
            if (aiZlm == null) {
                throw new RuntimeException("调用ZLMediaKit添加视频流失败");
            }

            // 设置关联关系并保存Zlm
            aiZlm.setCameraId(aiCamera.getId());
            aiZlmService.save(aiZlm);
            zlmSaved = true;
            cameraSaved = true;

            // 添加重试机制获取视频信息
            Map<String, Object> videoInfo = null;
            int retryCount = 0;
            int maxRetries = 5; // 最大重试次数
            long retryInterval = 500; // 重试间隔(ms)

            while (retryCount < maxRetries) {
                try {
                    videoInfo = zlmediakitService.getVideoMsg(aiZlm);

                    // 检查是否返回错误
                    if (videoInfo.containsKey("error")) {
                        if (retryCount < maxRetries - 1) {
                            Thread.sleep(retryInterval);
                            retryCount++;
                            continue;
                        }
                        throw new RuntimeException("获取视频信息失败: " + videoInfo.get("error"));
                    }

                    // 检查信息是否完整
                    if (videoInfo.containsKey("width") && videoInfo.containsKey("height") &&
                            videoInfo.containsKey("fps") && videoInfo.containsKey("aspectRatio")) {
                        break; // 信息完整，退出循环
                    }

                    if (retryCount < maxRetries - 1) {
                        Thread.sleep(retryInterval);
                        retryCount++;
                    } else {
                        throw new RuntimeException("获取视频信息不完整");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("获取视频信息被中断");
                }
            }

            // 提取视频参数
            int width = 0;
            int height = 0;
            int fps = 0;
            double aspectRatio = 0.0;

            try {
                width = (int) videoInfo.get("width");
                height = (int) videoInfo.get("height");

                // 处理FPS转换
                Object fpsObj = videoInfo.get("fps");
                if (fpsObj instanceof Double) {
                    fps = ((Double) fpsObj).intValue();
                } else if (fpsObj instanceof Integer) {
                    fps = (int) fpsObj;
                } else {
                    // 尝试解析字符串
                    try {
                        fps = Integer.parseInt(fpsObj.toString());
                    } catch (NumberFormatException e) {
                        throw new RuntimeException("FPS格式错误");
                    }
                }

                aspectRatio = (double) videoInfo.get("aspectRatio");
            } catch (ClassCastException e) {
                throw new RuntimeException("数据类型转换错误: " + e.getMessage());
            }

            // 验证参数有效性
            if (width <= 0 || height <= 0 || fps <= 0) {
                throw new RuntimeException("获取的视频信息无效");
            }

            // 更新摄像头详细信息
            aiCamera.setZlmId(aiZlm.getZlmId());
            aiCamera.setCameraStatus(1);
            aiCamera.setCameraWidth(width);
            aiCamera.setCameraHeight(height);
            aiCamera.setVideoRate(fps);
            aiCamera.setVideoScale(aspectRatio);
            aiCamera.setZlmUrl(aiZlm.getZlmUrl());

            if (!aiCameraService.updateById(aiCamera)) {
                throw new RuntimeException("更新摄像头信息失败");
            }

            return JSON.toJSONString(Result.success("添加成功", 1, null));

        } catch (Exception e) {
            // 错误处理：清理已创建的资源
            try {
                // 1. 如果ZLM流已创建，删除它
                if (aiZlm != null && zlmSaved) {
                    zlmediakitService.deleteVideo(aiZlm);
                }

                // 2. 如果ZLM记录已保存，删除它
                if (zlmSaved) {
                    aiZlmService.removeById(aiZlm.getZlmId());
                }

                // 3. 如果摄像头已保存，删除它
                if (cameraSaved) {
                    aiCameraService.removeById(aiCamera.getId());
                }
            } catch (Exception cleanupEx) {
                logger.error("资源清理失败: {}", cleanupEx.getMessage());
            }

            return JSON.toJSONString(Result.error("添加失败: " + e.getMessage()));
        }
    }

    /**
     * 更新摄像头信息
     * @param aiCamera 摄像头对象，包含更新后的摄像头信息
     * @return 返回更新摄像头的结果，以JSON格式封装
     */
    @PostMapping("/updateCamera")
    public String updateCamera(@RequestBody AiCamera aiCamera){
        // 检查分组内是否已存在该摄像头点位
        int i = aiCameraService.selectCameraGroupExists(aiCamera.getCameraLocation(), String.valueOf(aiCamera.getCameraGroup()));
        if (i != 0){
            // 点位已存在，返回提示信息
            Result result = Result.success(302,"该分组内已存在摄像机点位,修改失败",0,null);
            return JSON.toJSONString(result);
        }
        // 更新摄像头信息
        aiCameraService.updateById(aiCamera);
        return JSON.toJSONString(Result.success("修改成功",1,null));
    }

    /**
     * TODO 超级管理员查看的摄像头数量是所有用户的摄像头数量
     * 获取摄像头状态信息
     * @param token 令牌，用于从请求头中提取用户ID
     * @return 返回摄像头状态信息，以JSON格式封装
     */
    @GetMapping("/getCamerastus")
    public String getCamerastus(@RequestHeader("Authorization") String token){

        // 查询摄像头总数和工作中的摄像头数量
        int Camerasum = aiCameraService.selectAicameralist();
        int working = aiCameraService.selectWorkingCamera();

        // 计算工作中的摄像头占比
        String rate = "";
        Map<String, Object> map = new HashMap<>();
        map.put("Camerasum", Camerasum);
        map.put("working", working);
        if (Camerasum != 0) {
            double num = ((double) working) / Camerasum;
            rate = String.format("%.2f%%", num * 100);
            map.put("rate", rate);
        } else {
            // 没有摄像头，返回提示信息
            return JSON.toJSONString(Result.success("还未添加摄像头",0,map));
        }

        // 返回状态信息
        return JSON.toJSONString(Result.success("获取成功",1,map));
    }

    /**
     * 查询摄像头信息
     * @param id 摄像头ID
     * @return 返回摄像头信息，以JSON格式封装
     */
    @GetMapping("/selectCameraMsg")
    public String selectCameraMsg(@RequestParam(value = "id", required = false) String id) {
        // 查询摄像头信息
        AiCamera result = aiCameraService.getById(id);
        if (result == null){
            // 摄像头不存在，返回错误信息
            return JSON.toJSONString(Result.error("摄像头不存在"));
        }
        // 返回摄像头信息
        return JSON.toJSONString(Result.success("查询成功",1,result));
    }


    /**
     * 查询所有摄像头分组
     * @return
     */
    @GetMapping("/allcameragroup")
    public Result getAllCameraGroup() {

        // 查询所有摄像头分组
        List<AiCameraSector> list = cameraSectorService.list();
        return Result.success("查询成功",1,list);
    }


    private String generateCameraId() {
        String oldId = aiCameraService.selectlast();
        if (oldId == null || oldId.isEmpty()) {
            return "C001";
        }
        int numericPart = Integer.parseInt(oldId.substring(1)) + 1;
        return String.format("C%03d", numericPart);
    }

    private String getnowtime(){
        LocalDateTime now = LocalDateTime.now();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SS");

        String formattedDateTime = now.format(formatter);
        return formattedDateTime;
    }


    //获取大写
    public static String getupagreement(String originalString) {
        String firstFourChars = originalString.substring(0, 4); // 获取前四位字符
        return firstFourChars;
    }


    public static String generateFourCharUUID() {
        UUID uuid = UUID.randomUUID();
        String uuidStr = uuid.toString().replace("-", ""); // 去掉UUID中的连字符
        return uuidStr.substring(0, 4); // 提取前四个字符
    }
}
