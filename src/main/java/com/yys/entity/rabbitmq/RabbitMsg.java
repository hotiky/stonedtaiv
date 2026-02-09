package com.yys.entity.rabbitmq;

import lombok.Data;

@Data
public class RabbitMsg {
    private String taskId;
    private String timestamp;
    private String videoPath;
    private String imgPath;
//    private String uniqueId;
    private String alertId;
}

