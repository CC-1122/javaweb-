package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.SysRole;
import com.senzhi.entity.SysUser;
import com.senzhi.mapper.SysRoleMapper;
import com.senzhi.mapper.SysUserMapper;
import com.senzhi.mapper.SysUserRoleMapper;
import com.senzhi.service.SysUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * SysUserServiceImpl 业务实现 —— 账号查询、创建（密码 BCrypt 加密）、改密与停用。
 * <p>调用方：AuthController（登录取用户）、SysUserController（用户管理）；依赖：SysUserMapper、SysUserRoleMapper、SysRoleMapper、BCryptPasswordEncoder。</p>
 * <p>关键规则：密码只以 BCrypt 哈希形式落库；创建前校验登录名唯一；改密必须先校验原密码；停用走 logicDelete 置状态位。</p>
 * <p>作者：森知团队</p>
 */
@Service
public class SysUserServiceImpl implements SysUserService {

    private static final Logger log = LoggerFactory.getLogger(SysUserServiceImpl.class);

    @Autowired private SysUserMapper userMapper;
    @Autowired private SysUserRoleMapper userRoleMapper;
    @Autowired private SysRoleMapper roleMapper;
    private final BCryptPasswordEncoder bpe = new BCryptPasswordEncoder();

    @Override
    // 简单委托：按主键查用户，查不到返回 null。
    public SysUser getById(Integer userId) {
        return userMapper.selectById(userId);
    }

    @Override
    // 简单委托：按登录名查用户（登录鉴权时由调用方再比对密码哈希）。
    public SysUser getByUsername(String username) {
        return userMapper.selectByUsername(username);
    }

    @Override
    // 关键步骤：1. 纠正非法的每页条数；2. 开启 PageHelper 分页；3. 按登录名/姓名/状态三条件查询。
    public List<SysUser> list(String username, String realName, Integer status, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        return userMapper.selectList(username, realName, status);
    }

    @Override
    @Transactional
    // 关键步骤：1. 校验登录名未被占用；2. 用 BCrypt 把明文密码转成哈希；3. 置默认启用状态与创建时间后插入。
    public boolean create(SysUser user, String plainPassword) {
        SysUser exist = getByUsername(user.getUsername());
        if (exist != null) throw new BusinessException("用户名已存在: " + user.getUsername());
        user.setPasswordHash(bpe.encode(plainPassword));
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        return userMapper.insert(user) > 0;
    }

    @Override
    // 刷新 updatedAt 后整体更新（该 SQL 不包含 password_hash，改密请走 changePassword）。
    public boolean update(SysUser user) {
        user.setUpdatedAt(LocalDateTime.now());
        return userMapper.update(user) > 0;
    }

    @Override
    @Transactional
    // 关键步骤：1. 查用户；2. 用 BCrypt 校验原密码，不匹配抛"原密码错误"；3. 重新哈希新密码；4. 调 updatePassword 单字段更新。
    public boolean changePassword(Integer userId, String oldPwd, String newPwd) {
        SysUser user = getById(userId);
        if (user == null) throw new BusinessException("用户不存在");
        if (!bpe.matches(oldPwd, user.getPasswordHash())) {
            throw new BusinessException("原密码错误");
        }
        user.setPasswordHash(bpe.encode(newPwd));
        // update 语句不包含 password_hash，需单独更新
        return userMapper.updatePassword(userId, user.getPasswordHash()) > 0;
    }

    @Override
    // 停用账号：走 logicDelete 只置状态位，账号无法再登录但历史数据全部保留。
    public boolean disable(Integer userId) {
        return userMapper.logicDelete(userId) > 0;
    }

    @Override
    // 查用户角色后把 roleCode 抽成字符串列表，查不到时返回空列表。
    public List<String> getRoleCodesByUserId(Integer userId) {
        List<SysRole> roles = roleMapper.selectByUserId(userId);
        return roles == null ? new ArrayList<>()
            : roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList());
    }
}
