package com.senzhi.entity;

import java.time.LocalDateTime;

/** 物种样本实体 —— 对应 biz_sample 表 */
public class BizSample {
    private Integer sampleId;
    private Integer fileId;
    private Integer speciesId;
    private String  mediaType;
    private Integer sourceObsId;
    private Integer workAreaId;
    private LocalDateTime collectedAt;
    private Integer orgId;
    private Integer creatorId;
    private Integer auditStatus;
    private Integer deletedFlag;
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
