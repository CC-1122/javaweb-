package com.senzhi.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

/** 专家问题实体 —— 对应 expert_question 表 */
// 用途：用户向专家提问的工单，经派单、接单、答复、关闭等状态流转。
// 注意：无展示扩展字段，所有字段均对应 expert_question 表列。
// 作者：森知团队
public class ExpertQuestion {
    // 问题主键，自增
    private Integer qId;
    // 业务问题编号（唯一，对外展示用，如 Q20260101001）
    private String  questionNo;
    // 提问用户 ID，对应 sys_user.user_id
    private Integer askerId;
    // 指派的专家用户 ID，对应 sys_user.user_id；未派单时为 NULL
    private Integer expertId;
    // 问题标题
    private String  title;
    // 问题背景补充说明（长文本）
    private String  background;
    // 状态：PENDING_ASSIGN（待派单）/ TO_ACCEPT（待接单）/ PROCESSING（处理中）/ NEED_SUPPLY（需补充材料）/ ANSWERED（已答复）/ CLOSED（已关闭）
    private String  status;
    // 是否公开到问答列表：0 否 / 1 是
    private Integer isPublic;
    // 派单时间，未派单时为空
    private LocalDateTime assignedAt;
    // 问题关闭时间，未关闭时为空
    private LocalDateTime closedAt;
    // 提问时间（LocalDateTime）
    private LocalDateTime createdAt;

    public ExpertQuestion() {}

    @JsonProperty("qId")
    public Integer getQId()                    { return qId; }
    @JsonProperty("qId")
    public void setQId(Integer qId)            { this.qId = qId; }
    public String getQuestionNo()              { return questionNo; }
    public void setQuestionNo(String questionNo) { this.questionNo = questionNo; }
    public Integer getAskerId()                { return askerId; }
    public void setAskerId(Integer askerId)    { this.askerId = askerId; }
    public Integer getExpertId()               { return expertId; }
    public void setExpertId(Integer expertId)  { this.expertId = expertId; }
    public String getTitle()                   { return title; }
    public void setTitle(String title)         { this.title = title; }
    public String getBackground()              { return background; }
    public void setBackground(String background) { this.background = background; }
    public String getStatus()                  { return status; }
    public void setStatus(String status)       { this.status = status; }
    public Integer getIsPublic()               { return isPublic; }
    public void setIsPublic(Integer isPublic)  { this.isPublic = isPublic; }
    public LocalDateTime getAssignedAt()       { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }
    public LocalDateTime getClosedAt()         { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
