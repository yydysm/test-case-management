package com.projectmanage.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.projectmanage.controller.dto.TestCaseQueryRequest;
import com.projectmanage.controller.dto.TestCaseSaveRequest;
import com.projectmanage.entity.TestCase;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * 测试用例 Service 接口
 */
public interface TestCaseService extends IService<TestCase> {

    /** 根据用例编号查询 */
    TestCase getByCaseNo(Long projectId, String caseNo);

    /** 生成用例编号（如 TC-001） */
    String generateCaseNo(Long projectId);

    /** 分页查询用例列表 */
    Page<TestCase> pageList(TestCaseQueryRequest request);

    /** 新增或编辑用例 */
    TestCase saveOrUpdateCase(TestCaseSaveRequest request, Long operatorId);

    /** 复制用例（生成副本） */
    TestCase copyCase(Long caseId, Long operatorId);

    /** 导出 Excel */
    void exportExcel(TestCaseQueryRequest request, HttpServletResponse response) throws IOException;

    /** 导入 Excel */
    List<String> importExcel(Long projectId, MultipartFile file, Long operatorId) throws IOException;
}
