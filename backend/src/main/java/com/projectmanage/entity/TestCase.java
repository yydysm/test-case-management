package com.projectmanage.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 测试用例实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("test_case")
public class TestCase implements Serializable {

    /** 用例ID */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属项目ID */
    private Long projectId;

    /** 所属模块ID */
    private Long moduleId;

    /** 用例编号（如 TC-001） */
    private String caseNo;

    /** 用例标题 */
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
    private Integer priority;

    /** 用例类型：1=功能，2=性能，3=接口，4=UI */
    private Integer caseType;

    /** 状态：1=草稿，2=待评审，3=已通过，4=已废弃 */
    private Integer status;

    /** 用例版本号 */
    private String version;

    /** 标签（逗号分隔） */
    private String tags;

    /** 指派给（用户ID） */
    private Long assignedTo;

    /** 创建人ID */
    private Long createdBy;

    /** 最后更新人ID */
    private Long updatedBy;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除 */
    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}
