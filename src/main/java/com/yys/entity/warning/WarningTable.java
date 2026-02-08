package com.yys.entity.warning;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.util.List;


@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class WarningTable {

    @Id
    private String Id;

    private Integer userId;

    private String alertId;

    private String cameraPosition;

    private String monitoringTask;

    private List<String> alertType;

    private String videoTags;

    private String alertLevel;

    private String alertTime;

    private String capturedImage;

    private String capturedVideo;

    private String taskType;

}

