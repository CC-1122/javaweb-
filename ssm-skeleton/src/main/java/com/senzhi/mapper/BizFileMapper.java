package com.senzhi.mapper;

import com.senzhi.entity.BizFile;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 文件存储 Mapper */
/**
 * BizFileMapper —— 对应数据库 biz_file 表（文件元数据），并涉及 biz_file_relation 关联表。
 * <p>SQL 实现位于 resources/mapper/BizFileMapper.xml。</p>
 * <p>主要用途：文件中心，负责上传文件的记录、查询与业务对象（观察、样本、帖子等）的附件绑定。</p>
 * <p>作者：森知团队</p>
 */
public interface BizFileMapper {
    /**
     * 按文件名、文件类型、上传人条件查询文件记录。
     *
     * @param originalName 原始文件名关键字（模糊匹配），null 表示不限
     * @param fileType 文件类型（IMAGE/AUDIO/VIDEO/OTHER），null 表示不限
     * @param uploaderId 上传人 ID（sys_user.user_id），null 表示不限
     * @return 文件列表
     */
    List<BizFile> selectList(@Param("originalName") String originalName,
                             @Param("fileType") String fileType,
                             @Param("uploaderId") Integer uploaderId);

    /**
     * 按主键查询文件元数据。
     *
     * @param fileId 文件主键（biz_file.file_id）
     * @return 文件实体；不存在时返回 null
     */
    BizFile selectById(@Param("fileId") Integer fileId);

    /**
     * 新增文件记录（上传成功后落库）。
     *
     * @param entity 文件实体，含原始名、存储路径、类型、大小、上传人
     * @return 影响行数，1 表示成功
     */
    int insert(BizFile entity);
    /**
     * 按主键动态更新文件记录（仅更新非 null 字段）。
     *
     * @param entity 文件实体，按 fileId 定位
     * @return 影响行数
     */
    int update(BizFile entity);
    /**
     * 按主键删除文件记录。
     *
     * @param fileId 文件主键（biz_file.file_id）
     * @return 影响行数
     */
    int deleteById(@Param("fileId") Integer fileId);
    /**
     * 统计符合条件的文件数量（后台统计/配额校验）。
     *
     * @param fileType 文件类型，null 表示不限
     * @param uploaderId 上传人 ID，null 表示不限
     * @return 文件条数
     */
    int count(@Param("fileType") String fileType,
              @Param("uploaderId") Integer uploaderId);

    /** 统计某个业务对象（如 OBSERVATION）关联的指定类型文件数 */
    /**
     * 统计某个业务对象关联的指定类型文件数。
     *
     * @param targetType 业务对象类型（如 OBSERVATION、SAMPLE、POST）
     * @param targetId 业务对象主键
     * @param fileType 文件类型（IMAGE/AUDIO 等）
     * @return 关联文件条数
     */
    int countByTargetAndType(@Param("targetType") String targetType,
                             @Param("targetId") Integer targetId,
                             @Param("fileType") String fileType);

    /** 记录文件与业务对象的关联（如观察记录附件），已存在时不重复插入 */
    int insertRelation(@Param("fileId") Integer fileId,
                       @Param("targetType") String targetType,
                       @Param("targetId") Integer targetId,
                       @Param("purpose") String purpose);
}
