package com.projectmanage.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.projectmanage.entity.TestExecution;

import java.util.Map;

public interface TestExecutionService extends IService<TestExecution> {

    Map<String, Object> buildPlanWorkbench(Long planId);

    int generateExecutionsForPlan(Long planId, Long operatorId, Boolean force);

    TestExecution submitExecution(Long planId, Long caseId, Integer result,
                                  String actualResult, String remark,
                                  Integer duration, Long operatorId);
}
