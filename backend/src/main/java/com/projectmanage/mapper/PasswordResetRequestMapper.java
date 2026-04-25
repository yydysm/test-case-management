package com.projectmanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectmanage.entity.PasswordResetRequest;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PasswordResetRequestMapper extends BaseMapper<PasswordResetRequest> {

    @Delete("DELETE FROM password_reset_request WHERE username = #{username}")
    int deleteByUsername(String username);
}
