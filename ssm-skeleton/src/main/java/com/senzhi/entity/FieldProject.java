package com.senzhi.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 调查项目实体 —— 对应 field_project 表 */
// 用途：野外调查项目，一个项目下可包含多个任务（field_task）。
// 注意：无展示扩展字段，所有字段均对应 field_project 表列。
// 作者：森知团队
public class FieldProject {
    // 项目主键，自增
    private Integer projectId;
    // 所属单位 ID，对应 org_organization.org_id
    private Integer orgId;
    // 项目名称
    private String  name;
    // 项目负责人 ID，对应 sys_user.user_id
    private Integer leaderId;
    // 项目说明（最长 1000 字）
    private String  description;
    // 项目开始日期（LocalDate，格式 yyyy-MM-dd）
    private LocalDate startDate;
    // 项目结束日期（LocalDate，格式 yyyy-MM-dd）
    private LocalDate endDate;
    // 状态：1 进行中 / 0 已停用
    private Integer status;
    // 创建时间（LocalDateTime）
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
