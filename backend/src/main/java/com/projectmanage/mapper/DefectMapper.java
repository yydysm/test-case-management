package com.projectmanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectmanage.entity.Defect;
import org.apache.ibatis.annotations.Mapper;

/**
 * 缺陷 Mapper
 */
@Mapper
public interface DefectMapper extends BaseMapper<Defect> {
}
