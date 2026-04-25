package com.projectmanage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectmanage.entity.Defect;
import com.projectmanage.mapper.DefectMapper;
import com.projectmanage.service.DefectService;
import org.springframework.stereotype.Service;

/**
 * 缺陷 Service 实现
 */
@Service
public class DefectServiceImpl extends ServiceImpl<DefectMapper, Defect> implements DefectService {

    /**
     * 生成缺陷编号，格式：BUG-001
     */
    @Override
    public String generateDefectNo(Long projectId) {
        long count = lambdaQuery()
                .eq(Defect::getProjectId, projectId)
                .count();
        return String.format("BUG-%03d", count + 1);
    }
}
