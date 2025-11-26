package com.yys.service.camera;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yys.entity.camera.AiCamera;

import java.util.List;

public interface AiCameraService extends IService<AiCamera> {
    
    List<AiCamera> selectCameralist(Integer gId);
    
    boolean selectCameraExists(String cameraLocation);
    
    int selectCameraGroupExists(String cameraLocation, String cameraGroup);
    
    int selectAicameralist();
    
    int selectWorkingCamera();
    
    String selectlast();
}