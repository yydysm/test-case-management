package com.projectmanage.controller.dto;

import com.projectmanage.entity.SysUser;
import lombok.Data;

/**
 * 用户信息视图对象（脱敏，不含密码）
 */
@Data
public class UserInfoVO {

    /** 用户ID */
    private Long id;

    /** 用户名 */
    private String username;

    /** 真实姓名 */
    private String realName;

    /** 邮箱 */
    private String email;

    /** 手机号 */
    private String phone;

    /** 头像URL */
    private String avatar;

    /** 状态 */
    private Integer status;

    /** 角色列表（如 ["ADMIN", "TESTER"]） */
    private java.util.List<String> roles;

    /**
     * 从 SysUser 实体转换为 VO（脱敏）
     */
    public static UserInfoVO fromSysUser(SysUser user) {
        UserInfoVO vo = new UserInfoVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setAvatar(user.getAvatar());
        vo.setStatus(user.getStatus());
        return vo;
    }
}
