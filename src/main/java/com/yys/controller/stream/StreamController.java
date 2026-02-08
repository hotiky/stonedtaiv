package com.yys.controller.stream;

import com.alibaba.fastjson2.JSON;
import com.yys.entity.result.Result;
import com.yys.entity.zlm.AiZlm;
import com.yys.service.zlm.AiZlmService;
import com.yys.service.zlm.ZlmediakitService;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;


@RestController
@RequestMapping("/streams")
@CrossOrigin
@Slf4j
public class StreamController {

    private static final Logger logger = LoggerFactory.getLogger(StreamController.class);

    @Autowired
    private AiZlmService aiZlmService;

    @Autowired
    private ZlmediakitService zlmediakitService;


    /**
     * 启动视频流预览
     * @param requestBody 请求体，包含视频流地址等信息
     * @return 返回视频流预览的URL或错误信息
     */
    @PostMapping("/Preview")
    public String startStream(@RequestBody Map<String, Object> requestBody) {
        log.debug("启动视频流预览接口请求参数为：{}",requestBody);
        // 从请求体中获取视频流地址
        String stream = (String) requestBody.get("videostream");

        // 创建一个 AiZlm 对象，用于封装视频流信息
        AiZlm aiZlm = new AiZlm()
                .setZlmApp("test") // 设置 ZLM 应用名称
                .setZlmStream(generateFourCharUUID()) // 生成随机的流ID
                .setVideoStream(stream); // 设置视频流地址

        // 调用 ZLMediaKit 服务，获取视频流的播放URL
        String videoUrl = zlmediakitService.getVideo(aiZlm);
        log.debug("调用 ZLMediaKit 服务，获取视频流的播放URL：{}",videoUrl);
        if (videoUrl != null) {
            // 如果获取到视频流URL，返回成功信息
            return JSON.toJSONString(Result.success(200, "启动成功", 1, videoUrl));
        }
        // 如果未获取到视频流URL，返回失败信息
        return JSON.toJSONString(Result.success(500, "启动失败", 0, null));
    }

    @GetMapping("/getzlmStatus")
    public String getzlmStatus(@RequestParam(value = "id") Integer id,
                               @RequestParam(value = "schema",required = false) String schema) {

        AiZlm aiZlm = aiZlmService.getById(id);
        // 获取ZLM状态
        boolean isUsable = zlmediakitService.getZlmkey(aiZlm);

        // 如果未获取到ZLM状态，返回失败信息
        return JSON.toJSONString(Result.success(200, "查询成功", 0, isUsable));
    }

    /**
     * 启动指定ID的视频流
     * @param id 视频流的ID
     * @return 返回启动结果
     */
    @GetMapping("/startzlm")
    public String getStreamUrl(@RequestParam(value = "id") Integer id) {
        // 检查ID是否有效
        if (id == null || id <= 0) {
            logger.warn("无效的ID: {}", id);
            return JSON.toJSONString(Result.error("无效的ID"));
        }

        try {
            // 根据ID获取视频流信息
            AiZlm aiZlm = aiZlmService.getById(id);
            if (aiZlm == null) {
                logger.warn("未找到对应的流 id: {}", id);
                return JSON.toJSONString(Result.error("未找到对应的流"));
            }

            // 使用 synchronized 确保同一ID的流启动逻辑不会被重复执行
            synchronized (this) {
                // 检查视频流是否可用
                boolean isUsable = zlmediakitService.getZlmkey(aiZlm);
                if (!isUsable) {
                    logger.info("视频流开始播放 id: {}", id);
                    // 如果不可用，则启动视频流
                    zlmediakitService.getVideo(aiZlm);
                }
            }

            logger.info("id的流已成功启动: {}", id);
            // 返回启动成功信息
            return JSON.toJSONString(Result.success(200, "开启成功", 1, null));
        } catch (Exception e) {
            logger.error("处理id请求时出错: {}", id, e);
            // 如果发生异常，返回启动失败信息
            return JSON.toJSONString(Result.success(500, "开启失败", 1, null));
        }
    }

    /**
     * 停止指定ID的视频流
     * @param id 视频流的ID
     * @return 返回停止结果
     */
    @GetMapping("/stopzlm")
    public String stopStream(@RequestParam(value = "id") Integer id,
                             @RequestParam(value = "schema") String schema) {
        // 检查ID是否有效
        if (id == null || id <= 0) {
            logger.warn("无效的ID: {}", id);
            return JSON.toJSONString(Result.error("无效的ID"));
        }

        try {
            // 根据ID获取视频流信息
            AiZlm aiZlm = aiZlmService.getById(id);

            if (aiZlm == null) {
                logger.warn("未找到对应的流 id: {}", id);
                return JSON.toJSONString(Result.error("未找到对应的流"));
            }

            // 使用 synchronized 确保同一ID的流停止逻辑不会被重复执行
            synchronized (this) {
                // 检查视频流是否可用
                boolean isUsable = zlmediakitService.getZlmkey(aiZlm);
                if (isUsable) {
                    logger.info("停止视频流 id: {}", id);
                    // 如果可用，则停止视频流
                    zlmediakitService.deleteVideo(aiZlm);
                }
            }

            logger.info("id的流已成功停止: {}", id);
            // 返回停止成功信息
            return JSON.toJSONString(Result.success(200, "停止成功", 1, null));
        } catch (Exception e) {
            logger.error("处理id请求时出错: {}", id, e);
            // 如果发生异常，返回停止失败信息
            return JSON.toJSONString(Result.success(500, "停止失败", 1, null));
        }
    }
    public static String generateFourCharUUID() {
        UUID uuid = UUID.randomUUID();
        String uuidStr = uuid.toString().replace("-", ""); // 去掉UUID中的连字符
        return uuidStr.substring(0, 4); // 提取前四个字符
    }


}

