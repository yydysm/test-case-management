package com.projectmanage.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 需求实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("requirement")
public class Requirement implements Serializable {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属项目ID */
    private Long projectId;

    /** 需求编号 */
    private String reqKey;

    /** 需求标题 */
    private String title;

    /** 需求描述 */
    private String description;

    /** 优先级：1=低，2=中，3=高，4=紧急 */
    private Integer priority;

    /** 状态：1=草稿，2=进行中，3=已完成，4=已关闭 */
    private Integer status;

    /** 负责人ID */
    private Long ownerId;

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
