package com.yys.service.model;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yys.entity.model.AiModel;
import com.yys.entity.model.AiModelType;
import com.yys.entity.model.ModelPlan;


import java.util.List;

/**
 * 模型方案服务接口
 */
public interface ModelPlanService extends IService<ModelPlan> {

    //应用场景
    List<AiModelType> getModelTypes();
    
    /**
     * 根据场景和关键词获取模型方案列表
     * @param scene 场景
     * @param keyword 关键词
     * @return 模型方案列表
     */
    List<ModelPlan> getMainMsgList(String scene, String keyword);
    
    /**
     * 获取所有AI模型
     * @return AI模型列表
     */
    List<AiModel> selectAimodels();
}