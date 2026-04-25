package com.projectmanage.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 测试用例历史版本实体
 */
@Data
@TableName("test_case_history")
public class TestCaseHistory implements Serializable {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 用例ID */
    private Long caseId;

    /** 版本号 */
    private String version;

    /** 用例标题快照 */
    private String title;

    /** 测试步骤快照 */
    private String steps;

    /** 预期结果快照 */
    private String expectedResult;

    /** 变更说明 */
    private String changeSummary;

    /** 操作人ID */
    private Long createdBy;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
