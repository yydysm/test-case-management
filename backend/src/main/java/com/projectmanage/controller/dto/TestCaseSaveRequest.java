package com.projectmanage.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 测试用例新增/编辑请求
 */
@Data
public class TestCaseSaveRequest {

    /** 用例ID（编辑时传入，新增时为null） */
    private Long id;

    /** 所属项目ID */
    @NotNull(message = "项目ID不能为空")
    private Long projectId;

    /** 所属模块ID */
    private Long moduleId;

    /** 用例标题 */
    @NotBlank(message = "用例标题不能为空")
    private String title;

    /** 用例描述 */
    private String description;

    /** 前置条件 */
    private String precondition;

    /** 测试步骤（JSON字符串） */
    private String steps;

    /** 预期结果 */
    private String expectedResult;

    /** 优先级：1=低，2=中，3=高，4=紧急 */
    private Integer priority = 2;

    /** 用例类型：1=功能，2=性能，3=接口，4=UI */
    private Integer caseType = 1;

    /** 状态：1=草稿，2=待评审，3=已通过，4=已废弃 */
    private Integer status = 1;

    /** 标签（逗号分隔） */
    private String tags;

    /** 指派给（用户ID） */
    private Long assignedTo;
}
