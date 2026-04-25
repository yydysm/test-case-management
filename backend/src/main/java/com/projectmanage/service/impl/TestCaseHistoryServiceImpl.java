package com.projectmanage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectmanage.entity.TestCaseHistory;
import com.projectmanage.mapper.TestCaseHistoryMapper;
import com.projectmanage.service.TestCaseHistoryService;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class TestCaseHistoryServiceImpl extends ServiceImpl<TestCaseHistoryMapper, TestCaseHistory>
        implements TestCaseHistoryService {

    @Override
    public List<TestCaseHistory> listByCaseId(Long caseId) {
        return lambdaQuery()
                .eq(TestCaseHistory::getCaseId, caseId)
                .orderByDesc(TestCaseHistory::getCreatedAt)
                .list();
    }
}
