package com.senzhi.mapper;

import com.senzhi.entity.FieldDroneFlight;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 无人机架次记录 Mapper */
/**
 * FieldDroneFlightMapper —— 对应数据库 field_drone_flight 表（无人机架次记录表）。
 * <p>SQL 实现位于 resources/mapper/FieldDroneFlightMapper.xml。</p>
 * <p>主要用途：野外调查模块，记录无人机航拍架次（起降时间、航线、操作员）及查询。</p>
 * <p>作者：森知团队</p>
 */
public interface FieldDroneFlightMapper {
    /**
     * 按任务、操作员查询架次记录。
     *
     * @param taskId 所属任务 ID，null 表示不限
     * @param operatorId 操作员 ID，null 表示不限
     * @return 架次记录列表
     */
    List<FieldDroneFlight> selectList(@Param("taskId") Integer taskId,
                                      @Param("operatorId") Integer operatorId);

    /**
     * 按主键查询架次记录。
     *
     * @param flightId 架次主键（field_drone_flight.flight_id）
     * @return 架次实体；不存在时返回 null
     */
    FieldDroneFlight selectById(@Param("flightId") Integer flightId);

    /**
     * 新增架次记录（回填自增主键）。
     *
     * @param entity 架次实体，含任务、操作员、起降时间、航线等
     * @return 影响行数，1 表示成功
     */
    int insert(FieldDroneFlight entity);
    /**
     * 按主键更新架次记录。
     *
     * @param entity 架次实体，按 flightId 定位
     * @return 影响行数
     */
    int update(FieldDroneFlight entity);
    /**
     * 按主键删除架次记录。
     *
     * @param flightId 架次主键
     * @return 影响行数
     */
    int deleteById(@Param("flightId") Integer flightId);
    /**
     * 统计某个任务下的架次数量。
     *
     * @param taskId 任务 ID，null 表示不限
     * @return 架次条数
     */
    int count(@Param("taskId") Integer taskId);
}
