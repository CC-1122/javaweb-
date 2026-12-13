package com.senzhi.mapper;

import com.senzhi.entity.FieldSubArea;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 作业区分区 Mapper */
/**
 * FieldSubAreaMapper —— 对应数据库 field_sub_area 表（作业区分区表）。
 * <p>SQL 实现位于 resources/mapper/FieldSubAreaMapper.xml。</p>
 * <p>主要用途：作业区管理模块，负责作业区下分区的维护与查询。</p>
 * <p>作者：森知团队</p>
 */
public interface FieldSubAreaMapper {
    /**
     * 按作业区、名称、状态查询分区列表。
     *
     * @param areaId 所属作业区 ID（field_work_area.area_id），null 表示不限
     * @param name 分区名称关键字（模糊匹配），null 表示不限
     * @param status 分区状态：1 启用 / 0 停用，null 表示不限
     * @return 分区列表
     */
    List<FieldSubArea> selectList(@Param("areaId") Integer areaId,
                                 @Param("name") String name,
                                 @Param("status") Integer status);

    /**
     * 按主键查询分区。
     *
     * @param subAreaId 分区主键（field_sub_area.sub_area_id）
     * @return 分区实体；不存在时返回 null
     */
    FieldSubArea selectById(@Param("subAreaId") Integer subAreaId);

    /**
     * 新增分区。
     *
     * @param entity 分区实体，含所属作业区、名称、边界等
     * @return 影响行数，1 表示成功
     */
    int insert(FieldSubArea entity);
    /**
     * 按主键更新分区信息。
     *
     * @param entity 分区实体，按 subAreaId 定位
     * @return 影响行数
     */
    int update(FieldSubArea entity);
    /**
     * 按主键删除分区。
     *
     * @param subAreaId 分区主键
     * @return 影响行数
     */
    int deleteById(@Param("subAreaId") Integer subAreaId);
    /**
     * 统计某个作业区下的分区数量。
     *
     * @param areaId 作业区 ID
     * @return 分区条数
     */
    int count(@Param("areaId") Integer areaId);
}
