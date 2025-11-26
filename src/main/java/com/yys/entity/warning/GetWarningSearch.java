package com.yys.entity.warning;

import lombok.Data;

import java.util.List;

@Data
public class GetWarningSearch {

    List<String> alertTypes;
    String startTime;
    String endTime;
    String searchText;
    String faceData;
    Integer pageNum;
    Integer pageSize;
    Integer userId;
    List<String> cameraPosition;


}
