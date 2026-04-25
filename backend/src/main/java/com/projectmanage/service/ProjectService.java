package com.projectmanage.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.projectmanage.entity.Project;

/**
 * 项目 Service 接口
 */
public interface ProjectService extends IService<Project> {

    /**
     * 根据项目编码查询项目
     */
    Project getByCode(String code);

    /**
     * 检查项目编码是否已存在
     */
    boolean existsByCode(String code);
}
