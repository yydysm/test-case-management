package com.projectmanage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 测试计划-用例关联实体
 */
@Data
@TableName("test_plan_case")
public class TestPlanCase implements Serializable {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    private Long planId;

    private Long caseId;

    private Integer sortOrder;

    private LocalDateTime createdAt;
}
