package com.projectmanage.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.projectmanage.entity.Requirement;

import java.util.List;
import java.util.Map;

public interface RequirementService extends IService<Requirement> {

    String generateReqKey(Long projectId);

    Page<Requirement> pageList(Long current, Long size, List<Long> projectIds, String title);

    Requirement saveRequirement(Requirement requirement, Long operatorId);

    Map<String, Object> buildTraceabilityDetail(Long requirementId);
}
