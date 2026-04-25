package com.projectmanage.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 项目实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("project")
public class Project implements Serializable {

    /** 项目ID */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 项目名称 */
    private String name;

    /** 项目编码（唯一标识） */
    private String code;

    /** 项目描述 */
    private String description;

    /** 状态：1=进行中，2=已完成，0=已归档 */
    private Integer status;

    /** 项目负责人ID */
    private Long ownerId;

    /** 项目开始日期 */
    private LocalDate startDate;

    /** 项目结束日期 */
    private LocalDate endDate;

    /** 创建人ID */
    private Long createdBy;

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
