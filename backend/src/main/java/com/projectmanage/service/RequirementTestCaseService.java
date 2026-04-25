package com.projectmanage.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.projectmanage.entity.RequirementTestCase;

import java.util.List;

public interface RequirementTestCaseService extends IService<RequirementTestCase> {

    void bindCase(Long requirementId, Long caseId, Long operatorId);

    void unbindCase(Long requirementId, Long caseId);

    List<Long> listCaseIdsByRequirementId(Long requirementId);

    List<Long> listRequirementIdsByCaseId(Long caseId);
}
