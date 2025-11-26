package com.yys.mapper.camera;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yys.entity.camera.AiCamera;
import com.yys.entity.camera.CameraGroups;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AiCameraMapper extends BaseMapper<AiCamera> {

    List<CameraGroups> selectCameralistGroupByid();


}