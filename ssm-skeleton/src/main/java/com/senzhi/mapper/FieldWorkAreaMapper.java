package com.senzhi.mapper;

import com.senzhi.entity.FieldWorkArea;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 作业区 Mapper */
/**
 * FieldWorkAreaMapper —— 对应数据库 field_work_area 表（作业区表），权限过滤时联 org_member 表。
 * <p>SQL 实现位于 resources/mapper/FieldWorkAreaMapper.xml。</p>
 * <p>主要用途：作业区管理模块，负责作业区（调查样区/范围）的维护、启停用与权限过滤查询。</p>
 * <p>作者：森知团队</p>
 */
public interface FieldWorkAreaMapper {
    /**
     * 按单位、名称、状态查询未删除的作业区。
     *
     * @param orgId 所属单位 ID，null 表示不限
     * @param name 作业区名称关键字（模糊匹配），null 表示不限
     * @param status 状态：1 启用 / 0 停用，null 表示不限
     * @return 作业区列表
     */
    List<FieldWorkArea> selectList(@Param("orgId") Integer orgId,
                                   @Param("name") String name,
                                   @Param("status") Integer status);

    /**
     * 按主键查询未删除的作业区。
     *
     * @param areaId 作业区主键（field_work_area.area_id）
     * @return 作业区实体；不存在或已删除时返回 null
     */
    FieldWorkArea selectById(@Param("areaId") Integer areaId);

    /**
     * 按数据权限查询启用的作业区：平台管理员看全量，非管理员只能看自己所属单位的在职单位下的作业区。
     *
     * @param orgId 单位 ID 过滤条件，null 表示不限
     * @param name 作业区名称关键字（模糊匹配），null 表示不限
     * @param userId 当前登录用户 ID，用于成员身份判断
     * @param admin 是否平台管理员；true 时不做成员过滤
     * @return 当前用户可见的作业区列表
     */
    List<FieldWorkArea> selectAccessible(@Param("orgId") Integer orgId,
                                         @Param("name") String name,
                                         @Param("userId") Integer userId,
                                         @Param("admin") boolean admin);

    /**
     * 新增作业区（回填自增主键）。
     *
     * @param entity 作业区实体，含单位、名称、类型、生境、中心坐标、边界、版本号
     * @return 影响行数，1 表示成功
     */
    int insert(FieldWorkArea entity);
    /**
     * 按主键动态更新作业区（仅更新非 null 字段，并刷新 updated_at）。
     *
     * @param entity 作业区实体，按 areaId 定位
     * @return 影响行数
     */
    int update(FieldWorkArea entity);
    /**
     * 逻辑删除作业区（deleted_flag 置 1，数据保留）。
     *
     * @param areaId 作业区主键
     * @return 影响行数
     */
    int logicDelete(@Param("areaId") Integer areaId);
    /**
     * 停用作业区（status 置 0，不删除数据）。
     *
     * @param areaId 作业区主键
     * @return 影响行数
     */
    int deactivate(@Param("areaId") Integer areaId);
    /**
     * 统计作业区数量（用于后台统计与配额校验）。
     *
     * @param orgId 所属单位 ID，null 表示不限
     * @param status 状态，null 表示不限
     * @return 作业区条数
     */
    int count(@Param("orgId") Integer orgId,
              @Param("status") Integer status);

    /** 按单位查询作业区 */
    /**
     * 查询某个单位下的全部未删除作业区（下拉选项用），按名称升序。
     *
     * @param orgId 单位 ID
     * @return 作业区列表
     */
    List<FieldWorkArea> selectByOrgId(@Param("orgId") Integer orgId);
}
