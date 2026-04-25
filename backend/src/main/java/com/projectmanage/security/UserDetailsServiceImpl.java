package com.projectmanage.security;

import com.projectmanage.entity.SysUser;
import com.projectmanage.mapper.SysUserRoleMapper;
import com.projectmanage.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * UserDetailsService 实现
 * Spring Security 登录时调用此类加载用户信息
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final SysUserService sysUserService;
    private final SysUserRoleMapper sysUserRoleMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 根据用户名查询用户
        SysUser user = sysUserService.getByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在: " + username);
        }
        if (user.getStatus() != 1) {
            throw new UsernameNotFoundException("账号已被禁用: " + username);
        }

        // 从数据库加载角色列表，若没有则给默认角色
        List<String> roles = sysUserRoleMapper.selectRoleCodesByUserId(user.getId());
        if (roles == null || roles.isEmpty()) {
            // 兼容初始化阶段：admin 默认管理员，其它默认测试角色
            roles = "admin".equalsIgnoreCase(user.getUsername())
                    ? List.of("ADMIN")
                    : List.of("TESTER");
        }
        return new LoginUser(user, roles);
    }
}
