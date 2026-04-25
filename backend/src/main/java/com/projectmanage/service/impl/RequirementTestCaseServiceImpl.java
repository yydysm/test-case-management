package com.projectmanage.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectmanage.entity.RequirementTestCase;
import com.projectmanage.mapper.RequirementTestCaseMapper;
import com.projectmanage.service.RequirementTestCaseService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RequirementTestCaseServiceImpl extends ServiceImpl<RequirementTestCaseMapper, RequirementTestCase>
        implements RequirementTestCaseService {

    @Override
    public void bindCase(Long requirementId, Long caseId, Long operatorId) {
        boolean exists = lambdaQuery()
                .eq(RequirementTestCase::getRequirementId, requirementId)
                .eq(RequirementTestCase::getTestCaseId, caseId)
                .exists();
        if (exists) {
            return;
        }
        RequirementTestCase relation = new RequirementTestCase();
        relation.setRequirementId(requirementId);
        relation.setTestCaseId(caseId);
        relation.setCreatedBy(operatorId);
        save(relation);
    }

    @Override
    public void unbindCase(Long requirementId, Long caseId) {
        lambdaUpdate()
                .eq(RequirementTestCase::getRequirementId, requirementId)
                .eq(RequirementTestCase::getTestCaseId, caseId)
                .remove();
    }

    @Override
    public List<Long> listCaseIdsByRequirementId(Long requirementId) {
        return lambdaQuery()
                .eq(RequirementTestCase::getRequirementId, requirementId)
                .list()
                .stream()
                .map(RequirementTestCase::getTestCaseId)
                .toList();
    }

    @Override
    public List<Long> listRequirementIdsByCaseId(Long caseId) {
        return lambdaQuery()
                .eq(RequirementTestCase::getTestCaseId, caseId)
                .list()
                .stream()
                .map(RequirementTestCase::getRequirementId)
                .toList();
    }
}
