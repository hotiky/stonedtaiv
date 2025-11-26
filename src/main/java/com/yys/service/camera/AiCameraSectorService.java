package com.yys.service.camera;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yys.entity.camera.AiCamera;
import com.yys.entity.camera.AiCameraSector;
import com.yys.entity.result.Result;

import java.util.List;

public interface AiCameraSectorService extends IService<AiCameraSector> {
    
    Page<AiCamera> selectCameralistGroup(Integer groupName, Integer pageNum, Integer pageSize);

    AiCamera selectLastCamera();

    Result selectCameralistGroupbyid();
}