package com.projectmanage.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.projectmanage.entity.TestCaseHistory;
import java.util.List;

public interface TestCaseHistoryService extends IService<TestCaseHistory> {
    /** 查询用例的所有历史版本 */
    List<TestCaseHistory> listByCaseId(Long caseId);
}
