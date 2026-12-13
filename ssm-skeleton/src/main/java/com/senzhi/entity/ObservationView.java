package com.senzhi.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 观察记录列表 VO（含物种/任务/记录人名称） */
// 用途：观察记录列表页/接口用的视图对象（VO），把 biz_observation 与物种名、任务名、记录人名拼在一起展示。
// 注意：本类不落表；observerName、taskName、speciesName 为联表查询得到的展示扩展字段。
// 作者：森知团队
public class ObservationView {
    // 观察记录 ID，对应 biz_observation.obs_id
    private Integer obsId;
    // 记录人 ID，对应 sys_user.user_id
    private Integer observerId;
    // 数据归属单位 ID，对应 org_organization.org_id
    private Integer orgId;
    // 展示扩展字段：记录人姓名，联表 sys_user 得到
    private String  observerName;
    // 所属任务 ID，对应 field_task.task_id
    private Integer taskId;
    // 展示扩展字段：任务名称，联表 field_task 得到
    private String  taskName;
    // 物种 ID，对应 biz_species.species_id；可为空（待鉴定）
    private Integer speciesId;
    // 展示扩展字段：物种中文名，联表 biz_species 得到
    private String  speciesName;
    // 暂定名：鉴定前填写的临时中文名
    private String  tentativeName;
    // 观察日期（LocalDate，格式 yyyy-MM-dd）
    private LocalDate obsDate;
    // 个体数量，单位：只/株
    private Integer quantity;
    // 生境描述
    private String  habitat;
    // 行为描述
    private String  behavior;
    // 实测经度（WGS84 十进制度）
    private BigDecimal lng;
    // 实测纬度（WGS84 十进制度）
    private BigDecimal lat;
    // 定位原始经度（手工补位前设备返回的坐标）
    private BigDecimal rawLng;
    // 定位原始纬度（手工补位前设备返回的坐标）
    private BigDecimal rawLat;
    // 定位来源：GPS / MAP / MANUAL / MOCK
    private String  locSource;
    // 定位精度，单位：米
    private BigDecimal locPrecision;
    // 手工补位原因（补位时必填）
    private String  manualReason;
    // 补位审批状态：0 无补位 / 1 待审批 / 2 已通过 / 3 已驳回
    private Integer fixStatus;
    // 提交时的任务计划版本号，用于核对是否基于最新计划采集
    private Integer taskVersion;
    // 审核状态：0 待核实 / 1 已核实 / 2 已驳回
    private Integer auditStatus;
    // 备注/补充描述
    private String  description;
    // 创建时间（LocalDateTime）；页面展示用 getCreatedAtText()
    private LocalDateTime createdAt;

    public Integer getObsId() { return obsId; }
    public void setObsId(Integer obsId) { this.obsId = obsId; }
    public Integer getObserverId() { return observerId; }
    public void setObserverId(Integer observerId) { this.observerId = observerId; }
    public Integer getOrgId() { return orgId; }
    public void setOrgId(Integer orgId) { this.orgId = orgId; }
    public String getObserverName() { return observerName; }
    public void setObserverName(String observerName) { this.observerName = observerName; }
    public Integer getTaskId() { return taskId; }
    public void setTaskId(Integer taskId) { this.taskId = taskId; }
    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }
    public Integer getSpeciesId() { return speciesId; }
    public void setSpeciesId(Integer speciesId) { this.speciesId = speciesId; }
    public String getSpeciesName() { return speciesName; }
    public void setSpeciesName(String speciesName) { this.speciesName = speciesName; }
    public String getTentativeName() { return tentativeName; }
    public void setTentativeName(String tentativeName) { this.tentativeName = tentativeName; }
    public LocalDate getObsDate() { return obsDate; }
    public void setObsDate(LocalDate obsDate) { this.obsDate = obsDate; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public String getHabitat() { return habitat; }
    public void setHabitat(String habitat) { this.habitat = habitat; }
    public String getBehavior() { return behavior; }
    public void setBehavior(String behavior) { this.behavior = behavior; }
    public BigDecimal getLng() { return lng; }
    public void setLng(BigDecimal lng) { this.lng = lng; }
    public BigDecimal getLat() { return lat; }
    public void setLat(BigDecimal lat) { this.lat = lat; }
    public Integer getAuditStatus() { return auditStatus; }
    public void setAuditStatus(Integer auditStatus) { this.auditStatus = auditStatus; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getRawLng() { return rawLng; }
    public void setRawLng(BigDecimal rawLng) { this.rawLng = rawLng; }
    public BigDecimal getRawLat() { return rawLat; }
    public void setRawLat(BigDecimal rawLat) { this.rawLat = rawLat; }
    public String getLocSource() { return locSource; }
    public void setLocSource(String locSource) { this.locSource = locSource; }
    public BigDecimal getLocPrecision() { return locPrecision; }
    public void setLocPrecision(BigDecimal locPrecision) { this.locPrecision = locPrecision; }
    public String getManualReason() { return manualReason; }
    public void setManualReason(String manualReason) { this.manualReason = manualReason; }
    public Integer getFixStatus() { return fixStatus; }
    public void setFixStatus(Integer fixStatus) { this.fixStatus = fixStatus; }
    public Integer getTaskVersion() { return taskVersion; }
    public void setTaskVersion(Integer taskVersion) { this.taskVersion = taskVersion; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /** 便于 JSP 直接输出 */
    public String getObsDateText() { return obsDate == null ? "" : obsDate.toString(); }
    public String getCreatedAtText() {
        return createdAt == null ? "" : createdAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }
    public String getAuditText() {
        if (auditStatus == null) return "待核实";
        return auditStatus == 1 ? "已核实" : (auditStatus == 2 ? "已驳回" : "待核实");
    }
}
