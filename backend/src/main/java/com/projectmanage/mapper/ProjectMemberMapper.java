package com.projectmanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectmanage.entity.ProjectMember;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProjectMemberMapper extends BaseMapper<ProjectMember> {

    @Delete("DELETE FROM project_member WHERE user_id = #{userId}")
    int deleteByUserId(Long userId);
}
