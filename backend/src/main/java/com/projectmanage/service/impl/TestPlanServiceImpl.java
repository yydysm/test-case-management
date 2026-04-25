package com.projectmanage.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectmanage.entity.TestPlan;
import com.projectmanage.mapper.TestPlanMapper;
import com.projectmanage.service.TestPlanService;
import org.springframework.stereotype.Service;

@Service
public class TestPlanServiceImpl extends ServiceImpl<TestPlanMapper, TestPlan> implements TestPlanService {}
