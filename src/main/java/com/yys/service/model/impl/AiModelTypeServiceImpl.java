package com.yys.service.model.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yys.entity.model.AiModelType;
import com.yys.mapper.model.AiModelTypeMapper;
import com.yys.service.model.AiModelTypeService;
import org.springframework.stereotype.Service;

/**
 * 模型类型服务实现类
 */
@Service
public class AiModelTypeServiceImpl extends ServiceImpl<AiModelTypeMapper, AiModelType> implements AiModelTypeService {
}