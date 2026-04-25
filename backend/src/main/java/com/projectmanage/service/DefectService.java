package com.projectmanage.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.projectmanage.entity.Defect;

/**
 * 缺陷 Service 接口
 */
public interface DefectService extends IService<Defect> {

    /** 生成缺陷编号 */
    String generateDefectNo(Long projectId);
}
