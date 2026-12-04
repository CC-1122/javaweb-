package com.senzhi.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 样本列表视图对象（样本 + 物种 + 文件 + 创建人 + 关联观察数）
 * 由 SampleQueryMapper 联表查询返回，不落表。
 */
public class SampleView {

    private Integer sampleId;
    private Integer fileId;
    private Integer speciesId;
    private String  speciesName;
    private String  latinName;
    private String  mediaType;
    private Integer sourceObsId;
    private Integer workAreaId;
    private String  workAreaName;
    private LocalDateTime collectedAt;
    private Integer orgId;
    private Integer creatorId;
    private String  creatorName;
    private String  originalName;
    private String  storedPath;
    private String  fileUrl;
    private Integer auditStatus;
    private Integer deletedFlag;
    private Integer obsCount;
    private LocalDateTime createdAt;

    public Integer getSampleId() { return sampleId; }
    public void setSampleId(Integer sampleId) { this.sampleId = sampleId; }
    public Integer getFileId() { return fileId; }
    public void setFileId(Integer fileId) { this.fileId = fileId; }
    public Integer getSpeciesId() { return speciesId; }
    public void setSpeciesId(Integer speciesId) { this.speciesId = speciesId; }
    public String getSpeciesName() { return speciesName; }
    public void setSpeciesName(String speciesName) { this.speciesName = speciesName; }
    public String getLatinName() { return latinName; }
    public void setLatinName(String latinName) { this.latinName = latinName; }
    public String getMediaType() { return mediaType; }
    public void setMediaType(String mediaType) { this.mediaType = mediaType; }
    public Integer getSourceObsId() { return sourceObsId; }
    public void setSourceObsId(Integer sourceObsId) { this.sourceObsId = sourceObsId; }
    public Integer getWorkAreaId() { return workAreaId; }
    public void setWorkAreaId(Integer workAreaId) { this.workAreaId = workAreaId; }
    public String getWorkAreaName() { return workAreaName; }
    public void setWorkAreaName(String workAreaName) { this.workAreaName = workAreaName; }
    @JsonIgnore
    public LocalDateTime getCollectedAt() { return collectedAt; }
    public void setCollectedAt(LocalDateTime collectedAt) { this.collectedAt = collectedAt; }

    /** 给前端/接口用的字符串时间（避免 LocalDateTime 被序列化成数组） */
    public String getCollectedAtText() {
        return collectedAt == null ? null
                : collectedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
    public Integer getOrgId() { return orgId; }
    public void setOrgId(Integer orgId) { this.orgId = orgId; }
    public Integer getCreatorId() { return creatorId; }
    public void setCreatorId(Integer creatorId) { this.creatorId = creatorId; }
    public String getCreatorName() { return creatorName; }
    public void setCreatorName(String creatorName) { this.creatorName = creatorName; }
    public String getOriginalName() { return originalName; }
    public void setOriginalName(String originalName) { this.originalName = originalName; }
    public String getStoredPath() { return storedPath; }
    public void setStoredPath(String storedPath) { this.storedPath = storedPath; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public Integer getAuditStatus() { return auditStatus; }
    public void setAuditStatus(Integer auditStatus) { this.auditStatus = auditStatus; }
    public Integer getDeletedFlag() { return deletedFlag; }
    public void setDeletedFlag(Integer deletedFlag) { this.deletedFlag = deletedFlag; }
    public Integer getObsCount() { return obsCount; }
    public void setObsCount(Integer obsCount) { this.obsCount = obsCount; }
    @JsonIgnore
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getCreatedAtText() {
        return createdAt == null ? null
                : createdAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
