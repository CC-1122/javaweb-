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

    boolean canReadSample(@Param("fileId") Integer fileId, @Param("userId") Integer userId);
    boolean canReadQuestionFile(@Param("fileId") Integer fileId, @Param("userId") Integer userId);
    int attachQuestion(@Param("fileId") Integer fileId, @Param("questionId") Integer questionId);
    int insert(BizFile entity);
    int update(BizFile entity);
    int deleteById(@Param("fileId") Integer fileId);
    int count(@Param("fileType") String fileType,
              @Param("uploaderId") Integer uploaderId);
}
