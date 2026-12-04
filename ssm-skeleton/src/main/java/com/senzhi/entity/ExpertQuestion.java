package com.senzhi.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

/** 专家问题实体 —— 对应 expert_question 表 */
public class ExpertQuestion {
    private Integer qId;
    private String  questionNo;
    private Integer askerId;
    private Integer expertId;
    private String  title;
    private String  background;
    private String  status;
    private Integer isPublic;
    private LocalDateTime assignedAt;
    private LocalDateTime closedAt;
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
