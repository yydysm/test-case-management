package com.projectmanage.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectmanage.common.BusinessException;
import com.projectmanage.entity.PasswordResetRequest;
import com.projectmanage.entity.SysUser;
import com.projectmanage.mapper.PasswordResetRequestMapper;
import com.projectmanage.service.PasswordResetRequestService;
import com.projectmanage.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 密码重置申请 Service 实现
 * 拼音转换使用简单映射表，无需额外依赖
 */
@Service
@RequiredArgsConstructor
public class PasswordResetRequestServiceImpl
        extends ServiceImpl<PasswordResetRequestMapper, PasswordResetRequest>
        implements PasswordResetRequestService {

    private final SysUserService sysUserService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitRequest(String username) {
        // 校验用户存在
        SysUser user = sysUserService.lambdaQuery()
                .eq(SysUser::getUsername, username)
                .one();
        if (user == null) {
            throw new BusinessException("用户名不存在，请确认后重试");
        }
        // 如果已有待处理申请，不重复提交
        boolean exists = lambdaQuery()
                .eq(PasswordResetRequest::getUsername, username)
                .eq(PasswordResetRequest::getStatus, 0)
                .exists();
        if (exists) {
            throw new BusinessException("您已提交过申请，请等待管理员处理");
        }
        PasswordResetRequest req = new PasswordResetRequest();
        req.setUsername(username);
        req.setRealName(user.getRealName() == null ? username : user.getRealName());
        req.setStatus(0);
        req.setCreatedAt(LocalDateTime.now());
        save(req);
    }

    @Override
    public List<PasswordResetRequest> listPending() {
        return lambdaQuery()
                .eq(PasswordResetRequest::getStatus, 0)
                .orderByAsc(PasswordResetRequest::getCreatedAt)
                .list();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String handleRequest(Long requestId, Long adminId) {
        PasswordResetRequest req = getById(requestId);
        if (req == null) throw new BusinessException("申请不存在");
        if (req.getStatus() == 1) throw new BusinessException("该申请已处理");

        SysUser user = sysUserService.lambdaQuery()
                .eq(SysUser::getUsername, req.getUsername())
                .one();
        if (user == null) throw new BusinessException("用户不存在");

        // 将密码重置为真实姓名的小写拼音
        String newPassword = toPinyin(user.getRealName() == null ? user.getUsername() : user.getRealName());
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        user.setPassword(encoder.encode(newPassword));
        sysUserService.updateById(user);

        // 标记申请为已处理
        req.setStatus(1);
        req.setHandledAt(LocalDateTime.now());
        req.setHandledBy(adminId);
        updateById(req);

        return newPassword;
    }

    // ---- 简易中文姓名转小写拼音 ----
    private static final String[][] PINYIN_TABLE = {
        {"张","zhang"},{"王","wang"},{"李","li"},{"赵","zhao"},{"刘","liu"},
        {"陈","chen"},{"杨","yang"},{"黄","huang"},{"周","zhou"},{"吴","wu"},
        {"徐","xu"},{"孙","sun"},{"朱","zhu"},{"马","ma"},{"胡","hu"},
        {"郭","guo"},{"林","lin"},{"何","he"},{"高","gao"},{"梁","liang"},
        {"郑","zheng"},{"罗","luo"},{"宋","song"},{"谢","xie"},{"唐","tang"},
        {"韩","han"},{"曹","cao"},{"许","xu"},{"邓","deng"},{"萧","xiao"},
        {"冯","feng"},{"曾","zeng"},{"程","cheng"},{"蔡","cai"},{"彭","peng"},
        {"潘","pan"},{"袁","yuan"},{"于","yu"},{"董","dong"},{"余","yu"},
        {"苏","su"},{"叶","ye"},{"吕","lv"},{"魏","wei"},{"蒋","jiang"},
        {"田","tian"},{"杜","du"},{"丁","ding"},{"沈","shen"},{"姜","jiang"},
        {"范","fan"},{"江","jiang"},{"傅","fu"},{"钟","zhong"},{"卢","lu"},
        {"汪","wang"},{"戴","dai"},{"崔","cui"},{"任","ren"},{"陆","lu"},
        {"廖","liao"},{"姚","yao"},{"方","fang"},{"金","jin"},{"邱","qiu"},
        {"夏","xia"},{"谭","tan"},{"韦","wei"},{"贾","jia"},{"邹","zou"},
        {"石","shi"},{"熊","xiong"},{"孟","meng"},{"秦","qin"},{"阎","yan"},
        {"薛","xue"},{"侯","hou"},{"雷","lei"},{"白","bai"},{"龙","long"},
        {"段","duan"},{"郝","hao"},{"孔","kong"},{"邵","shao"},{"史","shi"},
        {"毛","mao"},{"常","chang"},{"万","wan"},{"顾","gu"},{"赖","lai"},
        {"武","wu"},{"康","kang"},{"贺","he"},{"严","yan"},{"尹","yin"},
        {"钱","qian"},{"施","shi"},{"牛","niu"},{"洪","hong"},{"龚","gong"},
        // 常用字
        {"小","xiao"},{"大","da"},{"文","wen"},{"明","ming"},{"国","guo"},
        {"建","jian"},{"华","hua"},{"志","zhi"},{"强","qiang"},{"军","jun"},
        {"平","ping"},{"伟","wei"},{"芳","fang"},{"秀","xiu"},{"英","ying"},
        {"红","hong"},{"玲","ling"},{"丽","li"},{"静","jing"},{"敏","min"},
        {"燕","yan"},{"霞","xia"},{"珍","zhen"},{"梅","mei"},{"兰","lan"},
        {"测","ce"},{"试","shi"},{"开","kai"},{"发","fa"},{"产","chan"},
        {"品","pin"},{"经","jing"},{"理","li"},{"业","ye"},{"权","quan"},
        {"科","ke"},{"技","ji"},{"信","xin"},{"达","da"},{"博","bo"},
        {"宇","yu"},{"天","tian"},{"海","hai"},{"山","shan"},{"云","yun"}
    };

    private String toPinyin(String chineseName) {
        if (chineseName == null || chineseName.isBlank()) return "password123";
        StringBuilder sb = new StringBuilder();
        for (char c : chineseName.toCharArray()) {
            String ch = String.valueOf(c);
            boolean found = false;
            for (String[] entry : PINYIN_TABLE) {
                if (entry[0].equals(ch)) {
                    sb.append(entry[1]);
                    found = true;
                    break;
                }
            }
            if (!found) {
                // 非中文字符直接保留小写
                sb.append(ch.toLowerCase());
            }
        }
        return sb.toString();
    }
}
