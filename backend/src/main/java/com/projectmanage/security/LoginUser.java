package com.projectmanage.security;

import com.projectmanage.entity.SysUser;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Spring Security 用户详情实现
 * 包装 SysUser 供 Security 框架使用
 */
@Getter
public class LoginUser implements UserDetails {

    /** 系统用户实体 */
    private final SysUser sysUser;

    /** 角色权限列表 */
    private final List<String> roles;

    public LoginUser(SysUser sysUser, List<String> roles) {
        this.sysUser = sysUser;
        this.roles   = roles;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }

    @Override
    public String getPassword() { return sysUser.getPassword(); }

    @Override
    public String getUsername() { return sysUser.getUsername(); }

    @Override
    public boolean isAccountNonExpired()    { return true; }

    @Override
    public boolean isAccountNonLocked()     { return sysUser.getStatus() == 1; }

    @Override
    public boolean isCredentialsNonExpired(){ return true; }

    @Override
    public boolean isEnabled()              { return sysUser.getStatus() == 1; }
}
