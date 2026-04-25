package com.projectmanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectmanage.entity.SysUserRole;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {

    @Delete("DELETE FROM sys_user_role WHERE user_id = #{userId}")
    int deleteByUserId(Long userId);

    /**
     * 查询用户角色编码列表
     */
    @Select("""
        SELECT r.role_code
        FROM sys_user_role ur
        JOIN sys_role r ON ur.role_id = r.id
        WHERE ur.user_id = #{userId}
          AND r.status = 1
          AND r.deleted = 0
    """)
    List<String> selectRoleCodesByUserId(Long userId);
}
