package com.senzhi.mapper;

import com.senzhi.entity.BizFile;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 文件存储 Mapper */
public interface BizFileMapper {
    List<BizFile> selectList(@Param("originalName") String originalName,
                             @Param("fileType") String fileType,
                             @Param("uploaderId") Integer uploaderId);

    BizFile selectById(@Param("fileId") Integer fileId);

    int insert(BizFile entity);
    int update(BizFile entity);
    int deleteById(@Param("fileId") Integer fileId);
    int count(@Param("fileType") String fileType,
              @Param("uploaderId") Integer uploaderId);

    /** 统计某个业务对象（如 OBSERVATION）关联的指定类型文件数 */
    int countByTargetAndType(@Param("targetType") String targetType,
                             @Param("targetId") Integer targetId,
                             @Param("fileType") String fileType);
}
