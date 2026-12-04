package com.senzhi.mapper;

import com.senzhi.entity.SysOperationLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 操作日志 Mapper（任务书 8(2)） */
public interface SysOperationLogMapper {

    int insert(SysOperationLog entity);

    List<SysOperationLog> selectList(@Param("operatorId") Integer operatorId,
                                     @Param("operation") String operation,
                                     @Param("result") String result);
}
