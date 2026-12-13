package com.senzhi.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 样本列表视图对象（样本 + 物种 + 文件 + 创建人 + 关联观察数）
 * 由 SampleQueryMapper 联表查询返回，不落表。
 */
// 用途：样本列表页/接口用的视图对象（VO），把 biz_sample 与物种、文件、创建人、关联观察数拼在一起展示。
// 注意：本类不落表（由 SampleQueryMapper 联表查询返回）；speciesName、latinName、workAreaName、creatorName、originalName、storedPath、fileUrl、obsCount 均为展示扩展字段。
// 作者：森知团队
public class SampleView {

    // 样本 ID，对应 biz_sample.sample_id
    private Integer sampleId;
    // 媒体文件 ID，对应 biz_file.file_id
    private Integer fileId;
    // 物种 ID，对应 biz_species.species_id；可为空（未鉴定）
    private Integer speciesId;
    // 展示扩展字段：物种中文名，联表 biz_species 得到
    private String  speciesName;
    // 展示扩展字段：物种拉丁学名，联表 biz_species 得到
    private String  latinName;
    // 媒体类型：IMAGE（照片）/ AUDIO（录音）
    private String  mediaType;
    // 来源观察记录 ID，对应 biz_observation.obs_id
    private Integer sourceObsId;
    // 作业区 ID，对应 field_work_area.area_id
    private Integer workAreaId;
    // 展示扩展字段：作业区名称，联表 field_work_area 得到
    private String  workAreaName;
    // 采集时间（LocalDateTime；接口输出用 getCollectedAtText() 字符串）
    private LocalDateTime collectedAt;
    // 数据归属单位 ID，对应 org_organization.org_id
    private Integer orgId;
    // 创建（上传）人 ID，对应 sys_user.user_id
    private Integer creatorId;
    // 展示扩展字段：创建人姓名，联表 sys_user 得到
    private String  creatorName;
    // 展示扩展字段：原始文件名，联表 biz_file 得到
    private String  originalName;
    // 展示扩展字段：服务器存储路径，联表 biz_file 得到
    private String  storedPath;
    // 展示扩展字段：可访问的文件 URL，由 Service 拼接得到
    private String  fileUrl;
    // 审核状态：0 待审核 / 1 已通过 / 2 已驳回
    private Integer auditStatus;
    // 逻辑删除标记：0 正常 / 1 已删除
    private Integer deletedFlag;
    // 展示扩展字段：关联的观察记录数量，子查询统计得到，单位：条
    private Integer obsCount;
    // 创建时间（LocalDateTime；接口输出用 getCreatedAtText() 字符串）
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
