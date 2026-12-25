package com.senzhi.mapper;

import com.senzhi.entity.SysOperationLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 操作日志 Mapper（任务书 8(2)） */
/**
 * SysOperationLogMapper —— 对应数据库 sys_operation_log 表（系统操作日志表）。
 * <p>SQL 实现位于 resources/mapper/SysOperationLogMapper.xml。</p>
 * <p>主要用途：审计日志模块，通过 AOP 记录关键操作（谁在何时做了什么、结果如何），供后台追溯。</p>
 * <p>作者：森知团队</p>
 */
public interface SysOperationLogMapper {

    /**
     * 写入一条操作日志。
     *
     * @param entity 日志实体，含操作人、操作类型、目标、结果、IP、耗时等
     * @return 影响行数，1 表示成功
     */
    int insert(SysOperationLog entity);

    /**
     * 按操作人、操作类型、操作结果查询操作日志（按时间倒序）。
     *
     * @param operatorId 操作人 ID，null 表示不限
     * @param operation 操作类型/动作名称，null 表示不限
     * @param result 操作结果（如 SUCCESS 成功 / FAIL 失败），null 表示不限
     * @return 操作日志列表
     */
    List<SysOperationLog> selectList(@Param("operatorId") Integer operatorId,
                                     @Param("operation") String operation,
                                     @Param("result") String result);
}
