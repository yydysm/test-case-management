package com.projectmanage.controller.dto;

import lombok.Data;
import java.util.List;

/**
 * 测试用例分页查询请求
 */
@Data
public class TestCaseQueryRequest {

    /** 所属项目ID */
    private Long projectId;

    /** 所属模块ID */
    private Long moduleId;

    /** 用例标题（模糊搜索） */
    private String title;

    /** 优先级 */
    private Integer priority;

    /** 用例类型 */
    private Integer caseType;

    /** 状态 */
    private Integer status;

    /** 当前页码（默认1） */
    private Long current = 1L;

    /** 每页大小（默认20） */
    private Long size = 20L;

    /** 当前登录用户可访问的项目ID列表（非ADMIN时由Controller注入，不由前端传入） */
    private List<Long> allowedProjectIds;
}
