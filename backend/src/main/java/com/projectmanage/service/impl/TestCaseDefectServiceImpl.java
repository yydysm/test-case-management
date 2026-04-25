package com.projectmanage.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectmanage.entity.TestCaseDefect;
import com.projectmanage.mapper.TestCaseDefectMapper;
import com.projectmanage.service.TestCaseDefectService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TestCaseDefectServiceImpl extends ServiceImpl<TestCaseDefectMapper, TestCaseDefect>
        implements TestCaseDefectService {

    @Override
    public void bind(Long caseId, Long defectId, Long operatorId) {
        boolean exists = lambdaQuery()
                .eq(TestCaseDefect::getCaseId, caseId)
                .eq(TestCaseDefect::getDefectId, defectId)
                .exists();
        if (exists) return;

        TestCaseDefect rel = new TestCaseDefect();
        rel.setCaseId(caseId);
        rel.setDefectId(defectId);
        rel.setCreatedBy(operatorId);
        save(rel);
    }

    @Override
    public void unbind(Long caseId, Long defectId) {
        lambdaUpdate()
                .eq(TestCaseDefect::getCaseId, caseId)
                .eq(TestCaseDefect::getDefectId, defectId)
                .remove();
    }

    @Override
    public List<Long> listCaseIdsByDefectId(Long defectId) {
        return lambdaQuery()
                .eq(TestCaseDefect::getDefectId, defectId)
                .list()
                .stream().map(TestCaseDefect::getCaseId).distinct().toList();
    }

    @Override
    public List<Long> listDefectIdsByCaseId(Long caseId) {
        return lambdaQuery()
                .eq(TestCaseDefect::getCaseId, caseId)
                .list()
                .stream().map(TestCaseDefect::getDefectId).distinct().toList();
    }
}
