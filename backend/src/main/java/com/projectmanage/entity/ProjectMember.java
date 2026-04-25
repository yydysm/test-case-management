package com.projectmanage.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 项目成员实体
 */
@Data
@TableName("project_member")
public class ProjectMember implements Serializable {

    @TableId
    private Long id;

    /** 项目ID */
    private Long projectId;

    /** 用户ID */
    private Long userId;

    /** 项目内角色：OWNER/TESTER/DEVELOPER/VIEWER */
    private String role;

    /** 加入时间 */
    private LocalDateTime joinedAt;
}
