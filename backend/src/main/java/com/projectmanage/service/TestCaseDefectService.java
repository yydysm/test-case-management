package com.projectmanage.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.projectmanage.entity.TestCaseDefect;

import java.util.List;

public interface TestCaseDefectService extends IService<TestCaseDefect> {

    void bind(Long caseId, Long defectId, Long operatorId);

    void unbind(Long caseId, Long defectId);

    List<Long> listCaseIdsByDefectId(Long defectId);

    List<Long> listDefectIdsByCaseId(Long caseId);
}
