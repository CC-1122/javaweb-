package com.senzhi.entity;

import java.time.LocalDateTime;

/** 物种样本实体 —— 对应 biz_sample 表 */
// 用途：一段物种样本媒体（照片/录音）的档案，可关联来源观察记录。
// 注意：无展示扩展字段，所有字段均对应 biz_sample 表列；列表页展示用 SampleView。
// 作者：森知团队
public class BizSample {
    // 样本主键，自增
    private Integer sampleId;
    // 样本对应的媒体文件 ID，对应 biz_file.file_id（一条样本对应一条文件，唯一）
    private Integer fileId;
    // 所属物种 ID；为空表示尚未鉴定
    private Integer speciesId;
    // 媒体类型：IMAGE（照片）/ AUDIO（录音）
    private String  mediaType;
    // 来源观察记录 ID，对应 biz_observation.obs_id，可空
    private Integer sourceObsId;
    // 采集地所属作业区 ID，对应 field_work_area.area_id
    private Integer workAreaId;
    // 采集时间（LocalDateTime，精确到时分秒）
    private LocalDateTime collectedAt;
    // 数据归属单位 ID，对应 org_organization.org_id
    private Integer orgId;
    // 创建（上传）人 ID，对应 sys_user.user_id
    private Integer creatorId;
    // 审核状态：0 待审核 / 1 已通过 / 2 已驳回
    private Integer auditStatus;
    // 逻辑删除标记：0 正常 / 1 已删除
    private Integer deletedFlag;
    // 记录创建时间（LocalDateTime）
    private LocalDateTime createdAt;

    public BizSample() {}

    public Integer getSampleId()                   { return sampleId; }
    public void setSampleId(Integer sampleId)      { this.sampleId = sampleId; }
    public Integer getFileId()                     { return fileId; }
    public void setFileId(Integer fileId)          { this.fileId = fileId; }
    public Integer getSpeciesId()                  { return speciesId; }
    public void setSpeciesId(Integer speciesId)    { this.speciesId = speciesId; }
    public String getMediaType()                   { return mediaType; }
    public void setMediaType(String mediaType)     { this.mediaType = mediaType; }
    public Integer getSourceObsId()                { return sourceObsId; }
    public void setSourceObsId(Integer sourceObsId) { this.sourceObsId = sourceObsId; }
    public Integer getWorkAreaId()                 { return workAreaId; }
    public void setWorkAreaId(Integer workAreaId)  { this.workAreaId = workAreaId; }
    public LocalDateTime getCollectedAt()          { return collectedAt; }
    public void setCollectedAt(LocalDateTime collectedAt) { this.collectedAt = collectedAt; }
    public Integer getOrgId()                      { return orgId; }
    public void setOrgId(Integer orgId)            { this.orgId = orgId; }
    public Integer getCreatorId()                  { return creatorId; }
    public void setCreatorId(Integer creatorId)    { this.creatorId = creatorId; }
    public Integer getAuditStatus()                { return auditStatus; }
    public void setAuditStatus(Integer auditStatus) { this.auditStatus = auditStatus; }
    public Integer getDeletedFlag()                { return deletedFlag; }
    public void setDeletedFlag(Integer deletedFlag) { this.deletedFlag = deletedFlag; }
    public LocalDateTime getCreatedAt()            { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
