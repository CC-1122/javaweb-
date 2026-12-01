package com.senzhi.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 调查项目实体 —— 对应 field_project 表 */
public class FieldProject {
    private Integer projectId;
    private Integer orgId;
    private String  name;
    private Integer leaderId;
    private String  description;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer status;
    private LocalDateTime createdAt;

    public FieldProject() {}

    public Integer getProjectId()               { return projectId; }
    public void setProjectId(Integer projectId) { this.projectId = projectId; }
    public Integer getOrgId()                   { return orgId; }
    public void setOrgId(Integer orgId)         { this.orgId = orgId; }
    public String getName()                     { return name; }
    public void setName(String name)            { this.name = name; }
    public Integer getLeaderId()                { return leaderId; }
    public void setLeaderId(Integer leaderId)   { this.leaderId = leaderId; }
    public String getDescription()              { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getStartDate()             { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate()               { return endDate; }
    public void setEndDate(LocalDate endDate)   { this.endDate = endDate; }
    public Integer getStatus()                  { return status; }
    public void setStatus(Integer status)       { this.status = status; }
    public LocalDateTime getCreatedAt()         { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
