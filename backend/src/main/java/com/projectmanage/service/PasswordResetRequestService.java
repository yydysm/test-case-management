package com.projectmanage.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.projectmanage.entity.PasswordResetRequest;

import java.util.List;

public interface PasswordResetRequestService extends IService<PasswordResetRequest> {
    /** 提交忘记密码申请（无需登录） */
    void submitRequest(String username);

    /** 查询待处理申请列表 */
    List<PasswordResetRequest> listPending();

    /** 管理员处理：将指定用户密码重置为真实姓名小写拼音 */
    String handleRequest(Long requestId, Long adminId);
}
