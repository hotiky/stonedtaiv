package com.yys.service.camera;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yys.entity.camera.AiCamera;
import com.yys.mapper.camera.AiCameraMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AiCameraServiceImpl extends ServiceImpl<AiCameraMapper, AiCamera> implements AiCameraService {
    
    @Autowired
    private AiCameraMapper aiCameraMapper;
    
    @Override
    public List<AiCamera> selectCameralist(Integer gId) {
        return aiCameraMapper.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiCamera>()
                .eq(AiCamera::getCameraGroup, gId)
        );
    }
    
    @Override
    public boolean selectCameraExists(String cameraLocation) {
        // 查询指定位置的摄像头是否存在
        return aiCameraMapper.selectCount(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiCamera>()
                .eq(AiCamera::getCameraLocation, cameraLocation)
        ) > 0;
    }
    
    @Override
    public int selectCameraGroupExists(String cameraLocation, String cameraGroup) {
        // 查询指定分组中指定位置的摄像头数量
        Integer groupId = Integer.valueOf(cameraGroup);
        return aiCameraMapper.selectCount(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiCamera>()
                .eq(AiCamera::getCameraLocation, cameraLocation)
                .eq(AiCamera::getCameraGroup, groupId)
        );
    }
    
    @Override
    public int selectAicameralist() {
        // 查询摄像头总数
        return aiCameraMapper.selectCount(null);
    }
    
    @Override
    public int selectWorkingCamera() {
        // 查询工作中（状态为1）的摄像头数量
        return aiCameraMapper.selectCount(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiCamera>()
                .eq(AiCamera::getCameraStatus, 1)
        );
    }
    
    @Override
    public String selectlast() {
        // 查询最新的摄像头ID
        List<AiCamera> cameras = aiCameraMapper.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiCamera>()
                .orderByDesc(AiCamera::getId)
                .last("LIMIT 1")
        );
        
        if (!cameras.isEmpty()) {
            return cameras.get(0).getCameraId();
        }
        return null;
    }
}