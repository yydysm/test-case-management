package com.projectmanage.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 测试计划实体
 */
@Data
@TableName("test_plan")
public class TestPlan implements Serializable {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属项目ID */
    private Long projectId;

    /** 计划名称 */
    private String name;

    /** 计划描述 */
    private String description;

    /** 状态：1=未开始，2=进行中，3=已完成，4=已取消 */
    private Integer status;

    /** 计划开始日期 */
    private java.time.LocalDate startDate;

    /** 计划结束日期 */
    private java.time.LocalDate endDate;

    /** 创建人ID */
    private Long createdBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}
