package com.projectmanage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectmanage.common.BusinessException;
import com.projectmanage.entity.Defect;
import com.projectmanage.entity.Project;
import com.projectmanage.entity.Requirement;
import com.projectmanage.entity.TestCase;
import com.projectmanage.entity.TestExecution;
import com.projectmanage.mapper.RequirementMapper;
import com.projectmanage.service.DefectService;
import com.projectmanage.service.ProjectService;
import com.projectmanage.service.RequirementService;
import com.projectmanage.service.RequirementTestCaseService;
import com.projectmanage.service.TestCaseService;
import com.projectmanage.service.TestExecutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RequirementServiceImpl extends ServiceImpl<RequirementMapper, Requirement> implements RequirementService {

    private final ProjectService projectService;
    private final RequirementTestCaseService requirementTestCaseService;
    private final TestCaseService testCaseService;
    private final TestExecutionService testExecutionService;
    private final DefectService defectService;

    @Override
    public String generateReqKey(Long projectId) {
        Project project = projectService.getById(projectId);
        String prefix = project != null && StringUtils.hasText(project.getCode())
                ? project.getCode().toUpperCase()
                : "REQ";
        long count = lambdaQuery().eq(Requirement::getProjectId, projectId).count();
        return prefix + "-REQ-" + String.format("%03d", count + 1);
    }

    @Override
    public Page<Requirement> pageList(Long current, Long size, List<Long> projectIds, String title) {
        LambdaQueryWrapper<Requirement> wrapper = new LambdaQueryWrapper<Requirement>()
                .in(projectIds != null && !projectIds.isEmpty(), Requirement::getProjectId, projectIds)
                .like(StringUtils.hasText(title), Requirement::getTitle, title)
                .orderByDesc(Requirement::getCreatedAt);
        return page(new Page<>(current, size), wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Requirement saveRequirement(Requirement requirement, Long operatorId) {
        if (requirement.getProjectId() == null) {
            throw new BusinessException("projectId不能为空");
        }
        if (projectService.getById(requirement.getProjectId()) == null) {
            throw new BusinessException("所属项目不存在");
        }

        if (requirement.getId() == null) {
            requirement.setReqKey(generateReqKey(requirement.getProjectId()));
            requirement.setCreatedBy(operatorId);
            if (requirement.getStatus() == null) {
                requirement.setStatus(1);
            }
            if (requirement.getPriority() == null) {
                requirement.setPriority(2);
            }
            save(requirement);
            return requirement;
        }

        Requirement exist = getById(requirement.getId());
        if (exist == null) {
            throw new BusinessException("需求不存在");
        }
        requirement.setReqKey(exist.getReqKey());
        requirement.setCreatedBy(exist.getCreatedBy());
        updateById(requirement);
        return getById(requirement.getId());
    }

    @Override
    public Map<String, Object> buildTraceabilityDetail(Long requirementId) {
        Requirement requirement = getById(requirementId);
        if (requirement == null) {
            throw new BusinessException("需求不存在");
        }

        List<Long> caseIds = requirementTestCaseService.listCaseIdsByRequirementId(requirementId);
        List<TestCase> cases = caseIds.isEmpty()
                ? List.of()
                : testCaseService.listByIds(caseIds).stream()
                .sorted((a, b) -> Long.compare(caseIds.indexOf(a.getId()), caseIds.indexOf(b.getId())))
                .toList();

        List<TestExecution> executions = caseIds.isEmpty()
                ? List.of()
                : testExecutionService.lambdaQuery()
                .in(TestExecution::getCaseId, caseIds)
                .orderByDesc(TestExecution::getExecutedAt)
                .list();

        Map<Long, TestExecution> latestExecutionMap = new LinkedHashMap<>();
        for (TestExecution execution : executions) {
            latestExecutionMap.putIfAbsent(execution.getCaseId(), execution);
        }

        List<Defect> defects = caseIds.isEmpty()
                ? List.of()
                : defectService.lambdaQuery()
                .in(Defect::getCaseId, caseIds)
                .orderByDesc(Defect::getCreatedAt)
                .list();

        Set<Long> executionIds = executions.stream()
                .map(TestExecution::getId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        List<Defect> executionDefects = executionIds.isEmpty()
                ? List.of()
                : defectService.lambdaQuery()
                .in(Defect::getExecutionId, executionIds)
                .orderByDesc(Defect::getCreatedAt)
                .list();

        Map<Long, Defect> defectMap = new LinkedHashMap<>();
        addDefects(defectMap, defects);
        addDefects(defectMap, executionDefects);
        List<Defect> allDefects = new ArrayList<>(defectMap.values());

        long coveredCaseCount = cases.size();
        long caseCount = cases.size();
        long executedCount = latestExecutionMap.values().stream()
                .filter(e -> e.getResult() != null && e.getResult() != 0)
                .count();
        long passedCount = latestExecutionMap.values().stream()
                .filter(e -> Integer.valueOf(1).equals(e.getResult()))
                .count();
        long openDefectCount = allDefects.stream()
                .filter(d -> d.getStatus() != null && d.getStatus() != 4 && d.getStatus() != 5)
                .count();
        long highRiskDefectCount = allDefects.stream()
                .filter(d -> d.getStatus() != null && d.getStatus() != 4 && d.getStatus() != 5)
                .filter(d -> d.getSeverity() != null && d.getSeverity() >= 3)
                .count();

        String riskLevel;
        if (caseCount == 0 || executedCount == 0 || highRiskDefectCount > 0) {
            riskLevel = "HIGH";
        } else if (passedCount < caseCount || openDefectCount > 0) {
            riskLevel = "MEDIUM";
        } else {
            riskLevel = "LOW";
        }

        List<Map<String, Object>> caseRows = cases.stream().map(testCase -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", testCase.getId());
            row.put("caseNo", testCase.getCaseNo());
            row.put("title", testCase.getTitle());
            row.put("priority", testCase.getPriority());
            row.put("status", testCase.getStatus());
            row.put("latestExecution", latestExecutionMap.get(testCase.getId()));
            return row;
        }).toList();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("caseCount", caseCount);
        summary.put("coveredCaseCount", coveredCaseCount);
        summary.put("covered", coveredCaseCount > 0);
        summary.put("coverageRate", caseCount == 0 ? 0 : Math.round((coveredCaseCount * 10000.0) / caseCount) / 100.0);
        summary.put("executedCount", executedCount);
        summary.put("passedCount", passedCount);
        summary.put("defectCount", allDefects.size());
        summary.put("openDefectCount", openDefectCount);
        summary.put("highRiskDefectCount", highRiskDefectCount);
        summary.put("riskLevel", riskLevel);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("requirement", requirement);
        result.put("summary", summary);
        result.put("cases", caseRows);
        result.put("defects", allDefects);
        return result;
    }

    private void addDefects(Map<Long, Defect> target, Collection<Defect> defects) {
        for (Defect defect : defects) {
            target.putIfAbsent(defect.getId(), defect);
        }
    }
}
