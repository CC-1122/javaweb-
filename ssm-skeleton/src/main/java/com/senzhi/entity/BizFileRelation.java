package com.senzhi.entity;

/** 文件关联实体 —— 对应 biz_file_relation 表 */
// 用途：把 biz_file 中的文件挂到任意业务对象上（多态关联），如一篇文章的多张附件。
// 注意：无展示扩展字段，所有字段均对应 biz_file_relation 表列。
// 作者：森知团队
public class BizFileRelation {
    // 关联记录主键，自增
    private Integer id;
    // 被关联的文件 ID，对应 biz_file.file_id
    private Integer fileId;
    // 业务对象类型（如 SPECIES / OBSERVATION / SAMPLE / POST），与 targetId 组成多态外键
    private String  targetType;
    // 业务对象主键，指向由 targetType 指定的那张表
    private Integer targetId;
    // 文件用途：COVER（封面）/ ATTACH（附件）/ SPECS（证明材料）
    private String  purpose;

    public BizFileRelation() {}

    public Integer getId()                     { return id; }
    public void setId(Integer id)             { this.id = id; }
    public Integer getFileId()                { return fileId; }
    public void setFileId(Integer fileId)     { this.fileId = fileId; }
    public String getTargetType()              { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Integer getTargetId()               { return targetId; }
    public void setTargetId(Integer targetId) { this.targetId = targetId; }
    public String getPurpose()                { return purpose; }
    public void setPurpose(String purpose)    { this.purpose = purpose; }
}
