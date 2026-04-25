package com.projectmanage.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectmanage.common.BusinessException;
import com.projectmanage.entity.Project;
import com.projectmanage.entity.TestCase;
import com.projectmanage.entity.TestExecution;
import com.projectmanage.entity.TestPlan;
import com.projectmanage.entity.TestPlanCase;
import com.projectmanage.mapper.TestExecutionMapper;
import com.projectmanage.service.ProjectService;
import com.projectmanage.service.TestCaseService;
import com.projectmanage.service.TestExecutionService;
import com.projectmanage.service.TestPlanCaseService;
import com.projectmanage.service.TestPlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TestExecutionServiceImpl extends ServiceImpl<TestExecutionMapper, TestExecution>
        implements TestExecutionService {

    private final TestPlanService testPlanService;
    private final TestPlanCaseService testPlanCaseService;
    private final TestCaseService testCaseService;
    private final ProjectService projectService;

    @Override
    public Map<String, Object> buildPlanWorkbench(Long planId) {
        TestPlan plan = testPlanService.getById(planId);
        if (plan == null) {
            throw new BusinessException("测试计划不存在");
        }

        Project project = projectService.getById(plan.getProjectId());
        List<TestPlanCase> relations = testPlanCaseService.lambdaQuery()
                .eq(TestPlanCase::getPlanId, planId)
                .orderByAsc(TestPlanCase::getSortOrder)
                .orderByAsc(TestPlanCase::getCreatedAt)
                .list();

        List<Long> caseIds = relations.stream().map(TestPlanCase::getCaseId).toList();
        Map<Long, Integer> sortOrderMap = relations.stream()
                .collect(Collectors.toMap(TestPlanCase::getCaseId,
                        item -> item.getSortOrder() == null ? 0 : item.getSortOrder(),
                        (a, b) -> a,
                        LinkedHashMap::new));

        List<TestCase> cases = caseIds.isEmpty() ? List.of() : testCaseService.listByIds(caseIds);
        Map<Long, TestCase> caseMap = cases.stream().collect(Collectors.toMap(TestCase::getId, Function.identity()));

        List<TestExecution> executions = caseIds.isEmpty() ? List.of() : lambdaQuery()
                .eq(TestExecution::getPlanId, planId)
                .in(TestExecution::getCaseId, caseIds)
                .orderByDesc(TestExecution::getExecutedAt)
                .list();

        Map<Long, TestExecution> latestExecutionMap = new LinkedHashMap<>();
        for (TestExecution execution : executions) {
            latestExecutionMap.putIfAbsent(execution.getCaseId(), execution);
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Long caseId : caseIds) {
            TestCase testCase = caseMap.get(caseId);
            if (testCase == null) {
                continue;
            }
            TestExecution latest = latestExecutionMap.get(caseId);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("caseId", testCase.getId());
            row.put("caseNo", testCase.getCaseNo());
            row.put("title", testCase.getTitle());
            row.put("priority", testCase.getPriority());
            row.put("status", testCase.getStatus());
            row.put("caseVersion", testCase.getVersion());
            row.put("sortOrder", sortOrderMap.getOrDefault(caseId, 0));
            row.put("latestExecution", latest);
            rows.add(row);
        }

        rows.sort(Comparator.comparingInt(row -> Integer.parseInt(String.valueOf(row.get("sortOrder")))));

        long total = rows.size();
        long executed = rows.stream()
                .map(row -> (TestExecution) row.get("latestExecution"))
                .filter(item -> item != null && item.getResult() != null && item.getResult() != 0)
                .count();
        long passed = rows.stream()
                .map(row -> (TestExecution) row.get("latestExecution"))
                .filter(item -> item != null && Integer.valueOf(1).equals(item.getResult()))
                .count();
        long failed = rows.stream()
                .map(row -> (TestExecution) row.get("latestExecution"))
                .filter(item -> item != null && Integer.valueOf(2).equals(item.getResult()))
                .count();
        long blocked = rows.stream()
                .map(row -> (TestExecution) row.get("latestExecution"))
                .filter(item -> item != null && Integer.valueOf(3).equals(item.getResult()))
                .count();
        long skipped = rows.stream()
                .map(row -> (TestExecution) row.get("latestExecution"))
                .filter(item -> item != null && Integer.valueOf(4).equals(item.getResult()))
                .count();
        long pending = total - executed;

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total", total);
        summary.put("executed", executed);
        summary.put("pending", pending);
        summary.put("passed", passed);
        summary.put("failed", failed);
        summary.put("blocked", blocked);
        summary.put("skipped", skipped);
        summary.put("passRate", total == 0 ? 0 : Math.round((passed * 10000.0) / total) / 100.0);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("plan", plan);
        result.put("project", project);
        result.put("summary", summary);
        result.put("rows", rows);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int generateExecutionsForPlan(Long planId, Long operatorId, Boolean force) {
        TestPlan plan = testPlanService.getById(planId);
        if (plan == null) {
            throw new BusinessException("测试计划不存在");
        }

        List<TestPlanCase> relations = testPlanCaseService.lambdaQuery()
                .eq(TestPlanCase::getPlanId, planId)
                .list();
        if (relations.isEmpty()) {
            throw new BusinessException("当前计划尚未关联测试用例");
        }

        List<Long> caseIds = relations.stream().map(TestPlanCase::getCaseId).toList();
        if (Boolean.TRUE.equals(force)) {
            lambdaUpdate()
                    .eq(TestExecution::getPlanId, planId)
                    .eq(TestExecution::getResult, 0)
                    .remove();
        }

        Set<Long> existingCaseIds = lambdaQuery()
                .eq(TestExecution::getPlanId, planId)
                .in(TestExecution::getCaseId, caseIds)
                .list()
                .stream()
                .map(TestExecution::getCaseId)
                .collect(Collectors.toSet());

        List<TestCase> cases = testCaseService.listByIds(caseIds);
        Map<Long, TestCase> caseMap = cases.stream().collect(Collectors.toMap(TestCase::getId, Function.identity()));

        List<TestExecution> toSave = new ArrayList<>();
        for (Long caseId : caseIds) {
            if (existingCaseIds.contains(caseId)) {
                continue;
            }
            TestCase testCase = caseMap.get(caseId);
            if (testCase == null) {
                continue;
            }
            TestExecution execution = new TestExecution();
            execution.setPlanId(planId);
            execution.setProjectId(plan.getProjectId());
            execution.setCaseId(caseId);
            execution.setCaseVersion(testCase.getVersion());
            execution.setResult(0);
            execution.setRemark("");
            execution.setDuration(0);
            toSave.add(execution);
        }

        if (!toSave.isEmpty()) {
            saveBatch(toSave);
        }
        return toSave.size();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TestExecution submitExecution(Long planId, Long caseId, Integer result,
                                         String actualResult, String remark,
                                         Integer duration, Long operatorId) {
        TestPlan plan = testPlanService.getById(planId);
        if (plan == null) {
            throw new BusinessException("测试计划不存在");
        }
        TestCase testCase = testCaseService.getById(caseId);
        if (testCase == null) {
            throw new BusinessException("测试用例不存在");
        }
        boolean linked = testPlanCaseService.lambdaQuery()
                .eq(TestPlanCase::getPlanId, planId)
                .eq(TestPlanCase::getCaseId, caseId)
                .exists();
        if (!linked) {
            throw new BusinessException("该用例未关联到当前测试计划");
        }

        TestExecution execution = new TestExecution();
        execution.setPlanId(planId);
        execution.setProjectId(plan.getProjectId());
        execution.setCaseId(caseId);
        execution.setCaseVersion(testCase.getVersion());
        execution.setResult(result);
        execution.setActualResult(actualResult == null ? "" : actualResult.trim());
        execution.setRemark(remark == null ? "" : remark.trim());
        execution.setDuration(duration == null ? 0 : Math.max(duration, 0));
        execution.setExecutedBy(operatorId);
        execution.setExecutedAt(LocalDateTime.now());

        save(execution);
        return execution;
    }
}
