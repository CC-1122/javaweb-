package com.senzhi.service;

import java.util.List;

/**
 * SysUserRoleService 用户-角色关系业务接口 —— 维护"某个用户拥有哪些角色"，是权限判断的底座。
 * <p>调用方：SysUserController、SysUserRoleController；OrgService/AreaService/TaskService 等也会通过它判断 ADMIN / ORG_MGR 角色。</p>
 * <p>关键规则：角色以 roleCode（如 ADMIN、SUPER_ADMIN、ORG_MGR）参与业务判断，以 roleId 参与落库；assignRoles 为"先清空再写入"的全量覆盖式授权。</p>
 * <p>作者：森知团队</p>
 */
public interface SysUserRoleService {

    /**
     * 查询用户拥有的角色编码列表，用于业务侧做权限分支判断。
     * @param userId 用户主键 sys_user.user_id
     * @return 角色编码集合（如 ["ADMIN","ORG_MGR"]），没有任何角色时返回空列表
     */
    List<String> getRoleCodesByUserId(Integer userId);

    /**
     * 查询用户拥有的角色主键列表，用于角色分配页面回显已选中的角色。
     * @param userId 用户主键 sys_user.user_id
     * @return 角色主键集合 sys_role.role_id，没有角色时返回空列表
     */
    List<Integer> getRoleIdsByUserId(Integer userId);

    /**
     * 重新分配用户角色（全量覆盖）：先删除该用户原有角色，再批量写入新角色。
     * @param userId 被授权的用户主键
     * @param roleIds 新的角色主键集合；传 null 或空集合表示收回该用户全部角色
     * @param operatorId 操作者用户主键，用于记录是谁做的授权
     * @throws com.senzhi.common.result.BusinessException 用户不存在或角色主键非法时抛出
     */
    void assignRoles(Integer userId, List<Integer> roleIds, Integer operatorId);
}
