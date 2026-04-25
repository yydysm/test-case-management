package com.projectmanage.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统角色实体
 */
@Data
@TableName("sys_role")
public class SysRole implements Serializable {

    @TableId
    private Long id;

    /** 角色名称 */
    private String roleName;

    /** 角色编码（ADMIN/TESTER/DEVELOPER/VIEWER） */
    private String roleCode;

    /** 角色描述 */
    private String description;

    /** 状态：1启用，0禁用 */
    private Integer status;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
