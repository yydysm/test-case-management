package com.projectmanage.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectmanage.entity.TestPlanCase;
import com.projectmanage.mapper.TestPlanCaseMapper;
import com.projectmanage.service.TestPlanCaseService;
import org.springframework.stereotype.Service;

@Service
public class TestPlanCaseServiceImpl extends ServiceImpl<TestPlanCaseMapper, TestPlanCase>
        implements TestPlanCaseService {
}
