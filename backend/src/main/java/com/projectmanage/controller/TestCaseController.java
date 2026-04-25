package com.projectmanage.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectmanage.common.PageResult;
import com.projectmanage.common.Result;
import com.projectmanage.controller.dto.TestCaseQueryRequest;
import com.projectmanage.controller.dto.TestCaseSaveRequest;
import com.projectmanage.entity.TestCase;
import com.projectmanage.security.LoginUser;
import com.projectmanage.service.TestCaseHistoryService;
import com.projectmanage.service.TestCaseService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 测试用例 Controller
 */
@Slf4j
@RestController
@RequestMapping("/test-cases")
@RequiredArgsConstructor
public class TestCaseController {

    private final TestCaseService testCaseService;
    private final TestCaseHistoryService testCaseHistoryService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final com.projectmanage.service.ProjectMemberService projectMemberService;

    /**
     * 分页查询用例列表
     * GET /api/test-cases?projectId=1&title=xxx&current=1&size=20
     */
    @GetMapping
    public Result<PageResult<TestCase>> list(TestCaseQueryRequest request,
                                              @AuthenticationPrincipal LoginUser loginUser) {
        // 非ADMIN只能查自己参与项目的用例
        boolean isAdmin = loginUser.getRoles().contains("ADMIN");
        if (!isAdmin) {
            List<Long> myProjectIds = projectMemberService.lambdaQuery()
                    .eq(com.projectmanage.entity.ProjectMember::getUserId, loginUser.getSysUser().getId())
                    .list()
                    .stream().map(com.projectmanage.entity.ProjectMember::getProjectId).toList();
            if (myProjectIds.isEmpty()) {
                return Result.success(new PageResult<>(0L, List.of(), request.getCurrent(), request.getSize()));
            }
            request.setAllowedProjectIds(myProjectIds);
        }
        String cacheKey = "pm:case:list:" + request.getCurrent() + ":" + request.getSize() + ":"
                + request.getProjectId() + ":" + request.getTitle() + ":"
                + request.getPriority() + ":" + request.getCaseType() + ":" + request.getStatus();
        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached instanceof PageResult<?>) {
                @SuppressWarnings("unchecked")
                PageResult<TestCase> pageResult = (PageResult<TestCase>) cached;
                return Result.success(pageResult);
            }
        } catch (Exception ignored) {}

        Page<TestCase> page = testCaseService.pageList(request);
        PageResult<TestCase> result = new PageResult<>(
                page.getTotal(),
                page.getRecords(),
                page.getCurrent(),
                page.getSize()
        );

        try {
            redisTemplate.opsForValue().set(cacheKey, result, 5, TimeUnit.MINUTES);
        } catch (Exception ignored) {}

        return Result.success(result);
    }

    /**
     * 获取用例详情
     * GET /api/test-cases/{id}
     */
    @GetMapping("/{id}")
    public Result<TestCase> detail(@PathVariable Long id) {
        String cacheKey = "pm:case:detail:" + id;
        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached instanceof TestCase testCase) {
                return Result.success(testCase);
            }
        } catch (Exception ignored) {}

        TestCase testCase = testCaseService.getById(id);
        if (testCase == null) {
            return Result.fail("用例不存在");
        }

        try {
            redisTemplate.opsForValue().set(cacheKey, testCase, 10, TimeUnit.MINUTES);
        } catch (Exception ignored) {}

        return Result.success(testCase);
    }

    /**
     * 新增用例
     * POST /api/test-cases
     */
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @PostMapping
    public Result<TestCase> create(
            @Valid @RequestBody TestCaseSaveRequest request,
            @AuthenticationPrincipal LoginUser loginUser) {
        TestCase testCase = testCaseService.saveOrUpdateCase(
                request, loginUser.getSysUser().getId());
        evictCaseCache(testCase.getId());
        return Result.success("用例创建成功", testCase);
    }

    /**
     * 编辑用例
     * PUT /api/test-cases/{id}
     */
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @PutMapping("/{id}")
    public Result<TestCase> update(
            @PathVariable Long id,
            @Valid @RequestBody TestCaseSaveRequest request,
            @AuthenticationPrincipal LoginUser loginUser) {
        request.setId(id);
        TestCase testCase = testCaseService.saveOrUpdateCase(
                request, loginUser.getSysUser().getId());
        evictCaseCache(id);
        return Result.success("用例更新成功", testCase);
    }

    /**
     * 删除用例（逻辑删除）
     * DELETE /api/test-cases/{id}
     */
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        testCaseService.removeById(id);
        evictCaseCache(id);
        return Result.success();
    }

    /**
     * 批量删除
     * DELETE /api/test-cases/batch
     */
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @DeleteMapping("/batch")
    public Result<Void> deleteBatch(@RequestBody List<Long> ids) {
        testCaseService.removeByIds(ids);
        ids.forEach(this::evictCaseCache);
        return Result.success();
    }

    /**
     * 复制用例
     * POST /api/test-cases/{id}/copy
     */
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @PostMapping("/{id}/copy")
    public Result<TestCase> copy(
            @PathVariable Long id,
            @AuthenticationPrincipal LoginUser loginUser) {
        TestCase copy = testCaseService.copyCase(id, loginUser.getSysUser().getId());
        evictCaseCache(copy.getId());
        return Result.success("用例复制成功", copy);
    }

    /**
     * 导出 Excel
     * GET /api/test-cases/export?projectId=1
     */
    @GetMapping("/export")
    public void export(TestCaseQueryRequest request,
                       HttpServletResponse response) throws IOException {
        testCaseService.exportExcel(request, response);
    }

    /**
     * 查询用例历史版本
     * GET /api/test-cases/{id}/history
     */
    @GetMapping("/{id}/history")
    public Result<List<com.projectmanage.entity.TestCaseHistory>> history(
            @PathVariable Long id) {
        return Result.success(testCaseHistoryService.listByCaseId(id));
    }

    /**
     * 导入 Excel
     * POST /api/test-cases/import
     */
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @PostMapping("/import")
    public Result<Object> importExcel(
            @RequestParam Long projectId,
            @RequestParam MultipartFile file,
            @AuthenticationPrincipal LoginUser loginUser) throws IOException {
        List<String> errors = testCaseService.importExcel(
                projectId, file, loginUser.getSysUser().getId());

        evictCaseListCache();
        if (errors.isEmpty()) {
            return Result.success("导入成功");
        }
        return Result.success("导入完成，部分行存在错误", java.util.Map.of("errors", errors));
    }

    private void evictCaseCache(Long caseId) {
        try {
            evictCaseListCache();
            redisTemplate.delete("pm:case:detail:" + caseId);
        } catch (Exception ignored) {}
    }

    private void evictCaseListCache() {
        try {
            Set<String> keys = redisTemplate.keys("pm:case:list:*");
            if (keys != null && !keys.isEmpty()) redisTemplate.delete(keys);
        } catch (Exception ignored) {}
    }
}
