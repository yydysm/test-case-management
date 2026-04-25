package com.projectmanage.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 密码重置申请实体
 */
@Data
@TableName("password_reset_request")
public class PasswordResetRequest implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 申请人用户名 */
    private String username;

    /** 申请人真实姓名（冗余，方便管理员查看） */
    private String realName;

    /** 状态：0=待处理，1=已处理 */
    private Integer status;

    /** 申请时间 */
    private LocalDateTime createdAt;

    /** 处理时间 */
    private LocalDateTime handledAt;

    /** 处理人ID */
    private Long handledBy;
}
