package com.senzhi.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 观察记录列表 VO（含物种/任务/记录人名称） */
public class ObservationView {
    private Integer obsId;
    private Integer observerId;
    private Integer orgId;
    private String  observerName;
    private Integer taskId;
    private String  taskName;
    private Integer speciesId;
    private String  speciesName;
    private String  tentativeName;
    private LocalDate obsDate;
    private Integer quantity;
    private String  habitat;
    private String  behavior;
    private BigDecimal lng;
    private BigDecimal lat;
    private BigDecimal rawLng;
    private BigDecimal rawLat;
    private String  locSource;
    private BigDecimal locPrecision;
    private String  manualReason;
    private Integer fixStatus;
    private Integer taskVersion;
    private Integer auditStatus;
    private String  description;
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
