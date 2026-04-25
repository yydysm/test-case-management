package com.projectmanage.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 缺陷实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("defect")
public class Defect implements Serializable {

    /** 缺陷ID */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属项目ID */
    private Long projectId;

    /** 缺陷编号（如 BUG-001） */
    private String defectNo;

    /** 缺陷标题 */
    private String title;

    /** 缺陷描述 */
    private String description;

    /** 复现步骤 */
    private String stepsToRepro;

    /** 严重程度：1=轻微，2=一般，3=严重，4=致命 */
    private Integer severity;

    /** 优先级：1=低，2=中，3=高，4=紧急 */
    private Integer priority;

    /** 缺陷状态：1=新建，2=处理中，3=已修复，4=已关闭，5=已拒绝，6=重新打开 */
    private Integer status;

    /** 关联测试用例ID */
    private Long caseId;

    /** 关联执行记录ID */
    private Long executionId;

    /** 指派给（用户ID） */
    private Long assignedTo;

    /** 报告人ID */
    private Long reportedBy;

    /** 修复人ID */
    private Long fixedBy;

    /** 修复时间 */
    private LocalDateTime fixedAt;

    /** 关闭时间 */
    private LocalDateTime closedAt;

    /** 发现环境 */
    private String environment;

    /** 附件列表（JSON字符串） */
    private String attachments;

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
