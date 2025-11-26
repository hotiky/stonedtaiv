package com.yys.service.model;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yys.entity.model.AiModel;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 模型服务接口
 */
public interface AiModelService extends IService<AiModel> {

    List<AiModel> selectModel(String ids);

    
    /**
     * 根据模型ID列表获取模型信息列表
     * @param modelsId 模型ID列表
     * @return 模型信息列表
     */
    List<AiModel> getModelByModelList(List<Integer> modelsId);
}