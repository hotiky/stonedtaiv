package com.yys.service.model.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yys.entity.model.AiModel;
import com.yys.mapper.model.AiModelMapper;
import com.yys.service.model.AiModelService;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 模型服务实现类
 */
@Service
public class AiModelServiceImpl extends ServiceImpl<AiModelMapper, AiModel> implements AiModelService {

    @Override
    public List<AiModel> selectModel(String ids) {
        return this.lambdaQuery()
                .in(AiModel::getId, ids)
                .list();
    }

    @Override
    public List<AiModel> getModelByModelList(List<Integer> modelsId) {
        // 根据模型ID列表查询模型信息
        return this.lambdaQuery()
                .in(AiModel::getId, modelsId)
                .list();
    }
}