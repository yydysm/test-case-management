package com.projectmanage.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectmanage.common.BusinessException;
import com.projectmanage.controller.dto.TestCaseExcelDTO;
import com.projectmanage.controller.dto.TestCaseQueryRequest;
import com.projectmanage.controller.dto.TestCaseSaveRequest;
import com.projectmanage.entity.TestCase;
import com.projectmanage.entity.TestCaseHistory;
import com.projectmanage.mapper.TestCaseMapper;
import com.projectmanage.service.TestCaseHistoryService;
import com.projectmanage.service.TestCaseService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 测试用例 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TestCaseServiceImpl extends ServiceImpl<TestCaseMapper, TestCase>
        implements TestCaseService {

    private final TestCaseHistoryService historyService;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    // -------------------- 查询 --------------------

    @Override
    public TestCase getByCaseNo(Long projectId, String caseNo) {
        return lambdaQuery()
                .eq(TestCase::getProjectId, projectId)
                .eq(TestCase::getCaseNo, caseNo)
                .one();
    }

    /**
     * 生成用例编号，格式 TC-001（基于当前项目总数+1）
     */
    @Override
    public String generateCaseNo(Long projectId) {
        long count = lambdaQuery()
                .eq(TestCase::getProjectId, projectId)
                .count();
        return String.format("TC-%03d", count + 1);
    }

    /**
     * 分页查询，支持多条件过滤
     */
    @Override
    public Page<TestCase> pageList(TestCaseQueryRequest req) {
        LambdaQueryWrapper<TestCase> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(req.getProjectId() != null,   TestCase::getProjectId, req.getProjectId())
               .in(req.getAllowedProjectIds() != null && !req.getAllowedProjectIds().isEmpty(),
                   TestCase::getProjectId, req.getAllowedProjectIds())
               .eq(req.getModuleId()  != null,   TestCase::getModuleId,  req.getModuleId())
               .eq(req.getPriority()  != null,   TestCase::getPriority,  req.getPriority())
               .eq(req.getCaseType()  != null,   TestCase::getCaseType,  req.getCaseType())
               .eq(req.getStatus()    != null,   TestCase::getStatus,    req.getStatus())
               .like(StringUtils.hasText(req.getTitle()), TestCase::getTitle, req.getTitle())
               .orderByDesc(TestCase::getCreatedAt);

        return page(new Page<>(req.getCurrent(), req.getSize()), wrapper);
    }

    // -------------------- 新增 / 编辑 --------------------

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TestCase saveOrUpdateCase(TestCaseSaveRequest req, Long operatorId) {
        TestCase testCase;
        if (req.getId() != null) {
            // 编辑：校验用例是否存在
            testCase = getById(req.getId());
            if (testCase == null) {
                throw new BusinessException("用例不存在");
            }
            testCase.setUpdatedBy(operatorId);
        } else {
            // 新增：生成用例编号
            testCase = new TestCase();
            testCase.setCaseNo(generateCaseNo(req.getProjectId()));
            testCase.setVersion("V1.0");
            testCase.setCreatedBy(operatorId);
        }

        // 复制请求字段到实体
        BeanUtils.copyProperties(req, testCase, "id", "caseNo", "version");

        // 编辑时自动保存历史版本快照
        if (req.getId() != null) {
            TestCaseHistory history = new TestCaseHistory();
            history.setCaseId(testCase.getId());
            history.setVersion(testCase.getVersion() != null ? testCase.getVersion() : "V1.0");
            history.setTitle(testCase.getTitle());
            history.setSteps(testCase.getSteps());
            history.setExpectedResult(testCase.getExpectedResult());
            history.setChangeSummary("用例更新");
            history.setCreatedBy(operatorId);
            historyService.save(history);
        }

        saveOrUpdate(testCase);
        return testCase;
    }

    // -------------------- 复制用例 --------------------

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TestCase copyCase(Long caseId, Long operatorId) {
        TestCase source = getById(caseId);
        if (source == null) {
            throw new BusinessException("用例不存在，无法复制");
        }

        TestCase copy = new TestCase();
        BeanUtils.copyProperties(source, copy);
        // 清空主键，MyBatis-Plus 会自动生成新ID
        copy.setId(null);
        copy.setTitle(source.getTitle() + "-副本");
        copy.setCaseNo(generateCaseNo(source.getProjectId()));
        copy.setStatus(1);      // 副本默认草稿状态
        copy.setVersion("V1.0");
        copy.setCreatedBy(operatorId);
        copy.setUpdatedBy(null);
        copy.setCreatedAt(null);
        copy.setUpdatedAt(null);
        copy.setDeleted(null);

        save(copy);
        log.info("复制用例 [{}] -> 新用例 [{}]", source.getCaseNo(), copy.getCaseNo());
        return copy;
    }

    // -------------------- Excel 导出 --------------------

    @Override
    public void exportExcel(TestCaseQueryRequest req, HttpServletResponse response) throws IOException {
        // 查询全部（不分页）
        req.setSize((long) Integer.MAX_VALUE);
        req.setCurrent(1L);
        List<TestCase> list = pageList(req).getRecords();

        // 转换为 Excel DTO
        List<TestCaseExcelDTO> excelList = list.stream().map(tc -> {
            TestCaseExcelDTO dto = new TestCaseExcelDTO();
            BeanUtils.copyProperties(tc, dto, "priority", "caseType", "status");
            dto.setPriority(String.valueOf(tc.getPriority()));
            dto.setCaseType(String.valueOf(tc.getCaseType()));
            dto.setStatus(String.valueOf(tc.getStatus()));
            return dto;
        }).toList();

        // 设置响应头
        String filename = URLEncoder.encode("测试用例导出.xlsx", StandardCharsets.UTF_8)
                .replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + filename);
        response.setHeader("Access-Control-Expose-Headers", "Content-Disposition");

        EasyExcel.write(response.getOutputStream(), TestCaseExcelDTO.class)
                .sheet("测试用例")
                .doWrite(excelList);
    }

    // -------------------- Excel 导入 --------------------

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<String> importExcel(Long projectId, MultipartFile file, Long operatorId)
            throws IOException {
        List<String> errors   = new ArrayList<>();
        List<TestCase> toSave = new ArrayList<>();

        EasyExcel.read(file.getInputStream(), TestCaseExcelDTO.class,
            new AnalysisEventListener<TestCaseExcelDTO>() {
                int rowIndex = 1;

                @Override
                public void invoke(TestCaseExcelDTO dto, AnalysisContext ctx) {
                    rowIndex++;
                    // 标题不能为空
                    if (!StringUtils.hasText(dto.getTitle())) {
                        errors.add("第" + rowIndex + "行：用例标题不能为空");
                        return;
                    }
                    TestCase tc = new TestCase();
                    BeanUtils.copyProperties(dto, tc, "id", "caseNo", "priority", "caseType", "status");
                    tc.setId(null);
                    tc.setProjectId(projectId);
                    tc.setCaseNo(null);   // 后面统一生成
                    tc.setVersion("V1.0");
                    tc.setSteps(toJsonSteps(dto.getSteps()));
                    tc.setStatus(parseExcelEnum(dto.getStatus(), Map.of("草稿", 1, "待评审", 2, "已通过", 3, "已废弃", 4), 1));
                    tc.setPriority(parseExcelEnum(dto.getPriority(), Map.of("低", 1, "中", 2, "高", 3, "紧急", 4), 2));
                    tc.setCaseType(parseExcelEnum(dto.getCaseType(), Map.of("功能", 1, "性能", 2, "接口", 3, "UI", 4, "ui", 4), 1));
                    tc.setCreatedBy(operatorId);
                    toSave.add(tc);
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext ctx) {
                    log.info("Excel 解析完成，共 {} 条有效数据", toSave.size());
                }
            }).sheet().doRead();

        // 批量生成编号并保存
        if (!toSave.isEmpty()) {
            long base = lambdaQuery().eq(TestCase::getProjectId, projectId).count();
            for (int i = 0; i < toSave.size(); i++) {
                toSave.get(i).setCaseNo(String.format("TC-%03d", base + i + 1));
            }
            saveBatch(toSave);
        }

        return errors;
    }

    private String toJsonSteps(String steps) {
        if (!StringUtils.hasText(steps)) {
            return "[]";
        }
        String text = steps.trim();
        if ((text.startsWith("[") && text.endsWith("]")) || (text.startsWith("{") && text.endsWith("}"))) {
            try {
                OBJECT_MAPPER.readTree(text);
                return text;
            } catch (JsonProcessingException ignored) {
                // Invalid JSON-like text will be treated as normal step content.
            }
        }
        List<String> stepList = Arrays.stream(text.split("\\r?\\n|；|;"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
        if (stepList.isEmpty()) {
            stepList = List.of(text);
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(stepList);
        } catch (JsonProcessingException e) {
            throw new BusinessException("测试步骤转换失败");
        }
    }

    private Integer parseExcelEnum(String value, Map<String, Integer> labels, Integer defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        String text = value.trim();
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException ignored) {
            return labels.getOrDefault(text, defaultValue);
        }
    }
}
