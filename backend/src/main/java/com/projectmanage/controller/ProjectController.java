package com.projectmanage.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectmanage.common.BusinessException;
import com.projectmanage.common.PageResult;
import com.projectmanage.common.Result;
import com.projectmanage.entity.Project;
import com.projectmanage.entity.ProjectMember;
import com.projectmanage.entity.SysUser;
import com.projectmanage.security.LoginUser;
import com.projectmanage.service.ProjectMemberService;
import com.projectmanage.service.ProjectService;
import com.projectmanage.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 项目 Controller
 */
@RestController
@RequestMapping("/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectMemberService projectMemberService;
    private final SysUserService sysUserService;
    private final RedisTemplate<String, Object> redisTemplate;

    /** 项目分页列表（非ADMIN只返回自己参与的项目） */
    @GetMapping
    public Result<PageResult<Project>> list(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer status,
            @AuthenticationPrincipal LoginUser loginUser) {

        boolean isAdmin = loginUser.getRoles().contains("ADMIN");
        Long userId = loginUser.getSysUser().getId();

        // 非ADMIN：先查出该用户参与的项目ID列表
        List<Long> myProjectIds = null;
        if (!isAdmin) {
            myProjectIds = projectMemberService.lambdaQuery()
                    .eq(ProjectMember::getUserId, userId)
                    .list()
                    .stream().map(ProjectMember::getProjectId).toList();
            if (myProjectIds.isEmpty()) {
                return Result.success(new PageResult<>(0L, java.util.List.of(), current, size));
            }
        }

        final List<Long> finalProjectIds = myProjectIds;
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<Project>()
                .in(!isAdmin, Project::getId, finalProjectIds)
                .like(StringUtils.hasText(name), Project::getName, name)
                .eq(status != null, Project::getStatus, status)
                .orderByDesc(Project::getCreatedAt);

        Page<Project> page = projectService.page(new Page<>(current, size), wrapper);
        PageResult<Project> result = new PageResult<>(
                page.getTotal(), page.getRecords(), page.getCurrent(), page.getSize());
        return Result.success(result);
    }

    /** 项目详情 */
    @GetMapping("/{id}")
    public Result<Project> detail(@PathVariable Long id) {
        String cacheKey = "pm:project:detail:" + id;
        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached instanceof Project project) {
                return Result.success(project);
            }
        } catch (Exception ignored) {}

        Project project = projectService.getById(id);
        if (project == null) throw new BusinessException("项目不存在");

        try {
            redisTemplate.opsForValue().set(cacheKey, project, 10, TimeUnit.MINUTES);
        } catch (Exception ignored) {}

        return Result.success(project);
    }

    /** 新建项目 */
    @PreAuthorize("hasAnyRole('ADMIN')")
    @PostMapping
    public Result<Project> create(@RequestBody Project project,
                                  @AuthenticationPrincipal LoginUser loginUser) {
        if (StringUtils.hasText(project.getCode()) && projectService.existsByCode(project.getCode())) {
            throw new BusinessException("项目编码已存在");
        }
        project.setCreatedBy(loginUser.getSysUser().getId());
        project.setOwnerId(loginUser.getSysUser().getId());
        if (project.getStatus() == null) project.setStatus(1);
        projectService.save(project);

        ProjectMember owner = new ProjectMember();
        owner.setProjectId(project.getId());
        owner.setUserId(loginUser.getSysUser().getId());
        owner.setRole("OWNER");
        projectMemberService.save(owner);

        evictProjectCache(project.getId());
        return Result.success(project);
    }

    /** 更新项目 */
    @PreAuthorize("hasAnyRole('ADMIN')")
    @PutMapping("/{id}")
    public Result<Project> update(@PathVariable Long id, @RequestBody Project project) {
        Project exist = projectService.getById(id);
        if (exist == null) throw new BusinessException("项目不存在");
        if (StringUtils.hasText(project.getCode())
                && !project.getCode().equals(exist.getCode())
                && projectService.existsByCode(project.getCode())) {
            throw new BusinessException("项目编码已存在");
        }
        project.setId(id);
        projectService.updateById(project);

        evictProjectCache(id);
        return Result.success(projectService.getById(id));
    }

    /** 删除项目 */
    @PreAuthorize("hasAnyRole('ADMIN')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (projectService.getById(id) == null) throw new BusinessException("项目不存在");
        projectService.removeById(id);
        evictProjectCache(id);
        return Result.success();
    }

    /** 获取项目成员列表 */
    @GetMapping("/{id}/members")
    public Result<List<Map<String, Object>>> members(@PathVariable Long id) {
        if (projectService.getById(id) == null) throw new BusinessException("项目不存在");

        List<ProjectMember> members = projectMemberService.lambdaQuery()
                .eq(ProjectMember::getProjectId, id)
                .orderByDesc(ProjectMember::getJoinedAt)
                .list();

        List<Long> userIds = members.stream().map(ProjectMember::getUserId).distinct().toList();
        Map<Long, SysUser> userMap = userIds.isEmpty() ? new java.util.HashMap<>() :
                sysUserService.listByIds(userIds)
                        .stream().collect(Collectors.toMap(SysUser::getId, u -> u));

        List<Map<String, Object>> result = members.stream().map(m -> {
            SysUser u = userMap.get(m.getUserId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", m.getId());
            row.put("userId", m.getUserId());
            row.put("username", u != null ? u.getUsername() : "");
            row.put("realName", u != null ? u.getRealName() : "");
            row.put("email", u != null ? u.getEmail() : "");
            row.put("role", m.getRole());
            row.put("joinedAt", m.getJoinedAt());
            return row;
        }).toList();

        return Result.success(result);
    }

    /** 添加项目成员 */
    @PreAuthorize("hasAnyRole('ADMIN')")
    @PostMapping("/{id}/members")
    public Result<Void> addMember(@PathVariable Long id,
                                  @RequestBody Map<String, Object> body) {
        if (projectService.getById(id) == null) throw new BusinessException("项目不存在");
        Long userId = body.get("userId") == null ? null : Long.valueOf(body.get("userId").toString());
        String role = body.get("role") == null ? "VIEWER" : body.get("role").toString();
        if (userId == null) throw new BusinessException("userId不能为空");
        if (sysUserService.getById(userId) == null) throw new BusinessException("用户不存在");

        boolean exists = projectMemberService.lambdaQuery()
                .eq(ProjectMember::getProjectId, id)
                .eq(ProjectMember::getUserId, userId)
                .exists();
        if (exists) throw new BusinessException("该用户已在项目成员中");

        ProjectMember member = new ProjectMember();
        member.setProjectId(id);
        member.setUserId(userId);
        member.setRole(role);
        projectMemberService.save(member);
        evictProjectCache(id);
        return Result.success();
    }

    /** 移除项目成员 */
    @PreAuthorize("hasAnyRole('ADMIN')")
    @DeleteMapping("/{id}/members/{userId}")
    public Result<Void> removeMember(@PathVariable Long id, @PathVariable Long userId) {
        projectMemberService.lambdaUpdate()
                .eq(ProjectMember::getProjectId, id)
                .eq(ProjectMember::getUserId, userId)
                .remove();
        evictProjectCache(id);
        return Result.success();
    }

    /** 可选成员用户（用于下拉选择） */
    @GetMapping("/{id}/member-candidates")
    public Result<List<Map<String, Object>>> memberCandidates(@PathVariable Long id) {
        List<Long> existed = projectMemberService.lambdaQuery()
                .eq(ProjectMember::getProjectId, id)
                .list()
                .stream().map(ProjectMember::getUserId).toList();
        List<SysUser> users = sysUserService.lambdaQuery()
                .eq(SysUser::getStatus, 1)
                .notIn(existed != null && !existed.isEmpty(), SysUser::getId, existed)
                .orderByAsc(SysUser::getUsername)
                .list();

        List<Map<String, Object>> result = users.stream().map(u -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", u.getId());
            row.put("username", u.getUsername());
            row.put("realName", u.getRealName());
            row.put("email", u.getEmail());
            return row;
        }).toList();
        return Result.success(result);
    }

    private void evictProjectCache(Long projectId) {
        try {
            Set<String> listKeys = redisTemplate.keys("pm:project:list:*");
            if (listKeys != null && !listKeys.isEmpty()) redisTemplate.delete(listKeys);
            redisTemplate.delete("pm:project:detail:" + projectId);
        } catch (Exception ignored) {}
    }
}
