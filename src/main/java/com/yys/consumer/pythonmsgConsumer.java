package com.yys.consumer;

import com.alibaba.fastjson2.JSON;
import com.yys.config.RabbitMQconfig;
import com.yys.entity.model.AiModel;
import com.yys.entity.rabbitmq.RabbitMsg;
import com.yys.entity.task.DetectionTask;
import com.yys.entity.warning.WarningTable;
import com.yys.service.model.AiModelService;
import com.yys.service.radis.RadisService;
import com.yys.service.task.DetectionTaskService;
import com.yys.service.warning.WarningTableService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import static com.yys.util.ModelUtils.getModelIdList;

@Component
@RabbitListener(queues = {RabbitMQconfig.QUEUE_NAME})
@Slf4j
public class pythonmsgConsumer {

    @Autowired
    private WarningTableService warningTableService;

    @Autowired
    private DetectionTaskService detectionTaskService;

    @Autowired
    private AiModelService aiModelService;

    @Autowired
    private RadisService radisService;

    @RabbitHandler
    public void process(byte[] message) throws InterruptedException {

        try {
            // 将字节数组转换为字符串
            String jsonString = new String(message, StandardCharsets.UTF_8);
            // 将JSON字符串转换为对象
            RabbitMsg rabbitMsg = JSON.parseObject(jsonString, RabbitMsg.class);

            log.info("接收到的警告信息:{}", rabbitMsg.toString());

            // 获取任务信息
            DetectionTask detectionTask = detectionTaskService.selectDetectionByTaskId(rabbitMsg.getTaskId());

            // 获取模型名称
            List<Integer> modelsId = getModelIdList(detectionTask.getIds());
            List<AiModel> aiModels = aiModelService.getModelByModelList(modelsId);

//            StringBuilder modelName = new StringBuilder();
//
//            for (AiModel aiModel : aiModels) {
//                modelName.append(aiModel.getModelName()).append(",");
//            }
            List<String> modelName = aiModels.stream().map(AiModel::getModel).collect(Collectors.toList());

            // 创建警告表
            WarningTable warningTable = new WarningTable();
            warningTable.setId(getCurrentTimestampUsingInstant());
            warningTable.setCameraPosition(detectionTask.getCameraPosition());
            warningTable.setMonitoringTask(rabbitMsg.getTaskId());
            warningTable.setAlertType(modelName);
            warningTable.setAlertLevel(detectionTask.getAlertLevel());
            warningTable.setAlertTime(rabbitMsg.getTimestamp());
            String alertId = rabbitMsg.getAlertId();
            warningTable.setAlertId(alertId);

//            String uuid = rabbitMsg.getUniqueId();

            if (rabbitMsg.getVideoPath()==null){
                //保存图片
                warningTable.setCapturedImage(rabbitMsg.getImgPath());
                WarningTable savewarningTable= warningTableService.saveWarningTable(warningTable);
                String Id=savewarningTable.getId();
                radisService.setWarningTableId(alertId,Id);
            } else if (rabbitMsg.getImgPath()==null) {
                String guid = radisService.getWarningTableId(alertId);
                WarningTable warningTablevideo = warningTableService.getWarningTable(guid);
                warningTablevideo.setCapturedVideo(rabbitMsg.getVideoPath());
                warningTableService.saveWarningTable(warningTablevideo);
            }else {
                warningTable.setCapturedImage(rabbitMsg.getImgPath());
                warningTable.setCapturedVideo(rabbitMsg.getVideoPath());
                warningTableService.saveWarningTable(warningTable);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public String getCurrentTimestampUsingInstant() {
        return String.valueOf(Instant.now().toEpochMilli());
    }

}
