package com.yys.service.camera;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sun.org.apache.bcel.internal.generic.IF_ACMPEQ;
import com.yys.entity.camera.AiCamera;
import com.yys.entity.camera.AiCameraSector;
import com.yys.entity.camera.CameraGroups;
import com.yys.entity.result.Result;
import com.yys.mapper.camera.AiCameraMapper;
import com.yys.mapper.camera.AiCameraSectorMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AiCameraSectorServiceImpl extends ServiceImpl<AiCameraSectorMapper, AiCameraSector> implements AiCameraSectorService {
    
    @Autowired
    private AiCameraMapper aiCameraMapper;

    @Override
    public Page<AiCamera> selectCameralistGroup(Integer groupId, Integer pageNum, Integer pageSize) {
        // 参数校验，防止负数或零值
        if (pageNum == null || pageNum < 1) {
            pageNum = 1;
        }
        if (pageSize == null || pageSize < 1) {
            pageSize = 10;
        }

        // 创建分页对象
        Page<AiCamera> page = new Page<>(pageNum, pageSize);

        // 构建查询条件
        QueryWrapper<AiCamera> queryWrapper = new QueryWrapper<>();

        if (groupId != null){
            queryWrapper.eq("camera_group", groupId);
        }


        // 执行分页查询并返回结果
        Page<AiCamera> result = aiCameraMapper.selectPage(page, queryWrapper);
        
        // 确保总记录数正确设置
        if (result != null && result.getTotal() == 0 && !result.getRecords().isEmpty()) {
            // 如果总记录数为0但有记录，则手动查询总数
            QueryWrapper<AiCamera> countQuery = new QueryWrapper<>();
            countQuery.eq("camera_group", groupId);
            long total = aiCameraMapper.selectCount(countQuery);
            result.setTotal(total);
        }
        
        return result;
    }

    
    @Override
    public AiCamera selectLastCamera() {
        // 查询最新的摄像头记录（按ID倒序排列，取第一条）
        List<AiCamera> cameras = aiCameraMapper.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiCamera>()
                .orderByDesc(AiCamera::getId)
                .last("LIMIT 1")
        );
        
        return cameras.isEmpty() ? null : cameras.get(0);
    }

    @Override
    public Result selectCameralistGroupbyid() {
        List<CameraGroups> list = aiCameraMapper.selectCameralistGroupByid();
        if (list != null){
            return Result.success("获取列表成功", list.size(),list);
        }
        return Result.success("获取列表失败", 0,null);
    }
}