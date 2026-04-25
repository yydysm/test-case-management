package com.projectmanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectmanage.entity.SysUser;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 Mapper
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Delete("DELETE FROM sys_user WHERE id = #{id}")
    int physicalDeleteById(Long id);
}
