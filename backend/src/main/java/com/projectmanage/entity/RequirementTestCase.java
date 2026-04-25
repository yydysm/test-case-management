package com.projectmanage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 需求与测试用例关联实体
 */
@Data
@TableName("requirement_test_case")
public class RequirementTestCase implements Serializable {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    private Long requirementId;

    private Long testCaseId;

    private Long createdBy;

    private LocalDateTime createdAt;
}
