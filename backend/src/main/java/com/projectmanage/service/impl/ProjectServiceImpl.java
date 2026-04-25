package com.projectmanage.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectmanage.entity.Project;
import com.projectmanage.mapper.ProjectMapper;
import com.projectmanage.service.ProjectService;
import org.springframework.stereotype.Service;

/**
 * 项目 Service 实现
 */
@Service
public class ProjectServiceImpl extends ServiceImpl<ProjectMapper, Project> implements ProjectService {

    /**
     * 根据项目编码查询
     */
    @Override
    public Project getByCode(String code) {
        return lambdaQuery()
                .eq(Project::getCode, code)
                .one();
    }

    /**
     * 检查项目编码是否存在
     */
    @Override
    public boolean existsByCode(String code) {
        return lambdaQuery()
                .eq(Project::getCode, code)
                .exists();
    }
}
