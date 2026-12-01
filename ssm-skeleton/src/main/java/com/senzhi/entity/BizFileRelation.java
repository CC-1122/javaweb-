package com.senzhi.entity;

/** 文件关联实体 —— 对应 biz_file_relation 表 */
public class BizFileRelation {
    private Integer id;
    private Integer fileId;
    private String  targetType;
    private Integer targetId;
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
