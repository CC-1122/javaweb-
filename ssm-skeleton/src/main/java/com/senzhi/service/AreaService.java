package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.entity.FieldSubArea;
import com.senzhi.entity.FieldWorkArea;

import java.util.List;

/** 作业区 + 分区 服务接口 */
// 职责：维护"作业区（FieldWorkArea）+ 作业区下的分区（FieldSubArea）"两层空间数据，供任务、样点、统计使用。
// 调用方：AreaController；依赖：FieldWorkAreaMapper、FieldSubAreaMapper、OrgMemberMapper、SysUserRoleService。
// 关键规则：写操作要求 ADMIN/SUPER_ADMIN 或本单位的 ORG_MGR；停用是逻辑删除（status=0）而非物理删除；每次修改 versionNo 自增，便于前端做并发版本比对。
// 作者：森知团队
public interface AreaService {

    /** 创建作业区（Controller 已设置 creatorId） */
    // 入参 area：作业区实体，name、orgId、中心点经纬度、boundaryType/boundaryJson（边界）必填，其余由服务端初始化。
    // 入参 userId：操作者，用于校验"本单位管理者"权限。
    // 返回：落库后的作业区（带 areaId，versionNo=1，status=1，deletedFlag=0）。
    // 异常：名称为空、无权限、中心点坐标非法或边界几何非法时抛 BusinessException。
    FieldWorkArea create(FieldWorkArea area, Integer userId);

    /** 分页查询作业区列表（支持 orgId + keyword） */
    // 入参 orgId：按单位过滤，null 表示不限单位；keyword：名称模糊匹配；pageNum/pageSize：页码与每页条数（非法值由服务端纠正）。
    // 返回：PageInfo 分页对象，仅包含未停用（status=1、未删除）的作业区。
    // 说明：本方法不做数据权限过滤，前台"可选作业区"场景使用；按账号范围过滤请用 listForUser。
    PageInfo<FieldWorkArea> list(Integer orgId, String keyword, int pageNum, int pageSize);

    /**
     * 按当前登录账号的数据权限分页查询作业区。
     * <p>管理员可见全部；普通用户仅可见自己所属单位的作业区。</p>
     * @param orgId 单位过滤条件，null 表示不限
     * @param keyword 名称模糊匹配关键字，null 表示不过滤
     * @param pageNum 页码，从 1 开始；小于 1 时按 1 处理
     * @param pageSize 每页条数，非法值或超过 100 时按 10 处理
     * @param userId 当前登录用户主键，用于数据权限判断
     * @return 分页后的作业区列表
     */
    PageInfo<FieldWorkArea> listForUser(Integer orgId, String keyword, int pageNum, int pageSize, Integer userId);

    /**
     * 查询作业区详情，并校验当前用户是否有权访问。
     * @param areaId 作业区主键
     * @param userId 当前登录用户主键
     * @return 作业区实体
     * @throws com.senzhi.common.result.BusinessException 作业区不存在（"作业区不存在"）或不属于本单位（403）时抛出
     */
    FieldWorkArea getForUser(Integer areaId, Integer userId);

    /** 查询作业区详情 */
    // 入参 areaId：作业区主键；返回：作业区实体；不存在时抛 BusinessException("作业区不存在")。
    // 注意：本方法不做权限校验，内部调用或已确认权限的场景使用，对外接口应走 getForUser。
    FieldWorkArea getById(Integer areaId);

    /** 更新作业区（Controller 已设置 areaId） */
    // 入参 area：待更新字段，areaId 必填；boundaryType/boundaryJson 传 null 时保留原值。
    // 入参 userId：操作者，用于校验"本单位管理者"权限。
    // 异常：作业区不存在、无权限、坐标或边界非法时抛 BusinessException；成功后 versionNo 自动 +1。
    void update(FieldWorkArea area, Integer userId);

    /** 停用作业区（逻辑删除） */
    // 入参 areaId：作业区主键；userId：操作者，需为本单位管理者。
    // 效果：仅把 status 置 0、保留历史数据，不删除关联任务/样点；作业区不存在或无权限时抛 BusinessException。
    void deactivate(Integer areaId, Integer userId);

    /** 创建作业区分区（Controller 已设置 areaId） */
    // 入参 subArea：分区实体，areaId、name、boundaryJson（POLYGON 边界）必填。
    // 入参 userId：操作者，需为分区所属作业区单位的管理者。
    // 返回：落库后的分区（带 subAreaId，versionNo=1，status=1）；异常：作业区不存在、无权限、边界为空或非法。
    FieldSubArea addSubArea(FieldSubArea subArea, Integer userId);

    /** 修改分区边界或名称，版本号自动递增 */
    // 入参 subArea：subAreaId、name、boundaryJson 必填；areaId 以库中记录为准，忽略入参。
    // 入参 userId：操作者，需为所属单位管理者。
    // 异常：分区或所属作业区不存在（404）、名称为空、边界为空或非法、无权限时抛 BusinessException。
    void updateSubArea(FieldSubArea subArea, Integer userId);

    /** 停用分区，保留历史记录 */
    // 入参 subAreaId：分区主键；userId：操作者，需为所属单位管理者。
    // 效果：status 置 0 并 versionNo +1，不物理删除；分区/作业区不存在（404）或无权限时抛 BusinessException。
    void deactivateSubArea(Integer subAreaId, Integer userId);

    /** 查询作业区下的分区列表 */
    // 入参 areaId：作业区主键；返回：该作业区的分区集合（按数据库原有排序），作业区下无分区时返回空列表。
    List<FieldSubArea> listSubAreas(Integer areaId);
}
