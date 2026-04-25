package com.projectmanage.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 测试执行记录实体
 */
@Data
@TableName("test_execution")
public class TestExecution implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属计划ID（可为空） */
    private Long planId;

    /** 用例ID */
    private Long caseId;

    /** 项目ID */
    private Long projectId;

    /** 执行时的用例版本号 */
    private String caseVersion;

    /** 执行结果：0=未执行，1=通过，2=失败，3=阻塞，4=跳过 */
    private Integer result;

    /** 实际结果描述 */
    private String actualResult;

    /** 备注 */
    private String remark;

    /** 执行耗时（秒） */
    private Integer duration;

    /** 执行人 */
    private Long executedBy;

    /** 执行时间 */
    private LocalDateTime executedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
