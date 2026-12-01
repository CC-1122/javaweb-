package com.senzhi.mapper;

import com.senzhi.entity.FieldDroneFlight;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 无人机架次记录 Mapper */
public interface FieldDroneFlightMapper {
    List<FieldDroneFlight> selectList(@Param("taskId") Integer taskId,
                                      @Param("operatorId") Integer operatorId);

    FieldDroneFlight selectById(@Param("flightId") Integer flightId);

    int insert(FieldDroneFlight entity);
    int update(FieldDroneFlight entity);
    int deleteById(@Param("flightId") Integer flightId);
    int count(@Param("taskId") Integer taskId);
}
