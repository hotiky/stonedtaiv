package com.yys.service.model.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yys.entity.model.AiModel;
import com.yys.entity.model.AiModelType;
import com.yys.entity.model.ModelPlan;
import com.yys.mapper.model.AiModelMapper;
import com.yys.mapper.model.AiModelTypeMapper;
import com.yys.mapper.model.ModelPlanMapper;
import com.yys.service.model.AiModelService;
import com.yys.service.model.ModelPlanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 模型方案服务实现类
 */
@Service
public class ModelPlanServiceImpl extends ServiceImpl<ModelPlanMapper, ModelPlan> implements ModelPlanService {
    
    @Autowired
    private AiModelMapper aiModelMapper;

    @Autowired
    private AiModelTypeMapper aiModelTypeMapper;

    @Override
    public List<AiModelType> getModelTypes() {
        QueryWrapper<AiModelType> queryWrapper = new QueryWrapper<AiModelType>();

        return aiModelTypeMapper.selectList(queryWrapper);


    }

    @Override
    public List<ModelPlan> getMainMsgList(String scene, String keyword) {
        LambdaQueryWrapper<ModelPlan> queryWrapper = new LambdaQueryWrapper<>();
        
        // 如果scene不为空，则添加场景查询条件（使用模糊匹配）
        if (scene != null && !scene.isEmpty()) {
            queryWrapper.like(ModelPlan::getScene, scene);
        }
        
        // 如果keyword不为空，则添加关键词查询条件（模糊查询modelName）
        if (keyword != null && !keyword.isEmpty()) {
            queryWrapper.like(ModelPlan::getModelName, keyword);
        }
        
        return this.list(queryWrapper);
    }
    
    @Override
    public List<AiModel> selectAimodels() {
        // 查询所有AI模型
        return aiModelMapper.selectList(null);
    }
}