package com.senzhi.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 识别结果实体 —— 对应 identify_result 表 */
public class IdentifyResult {
    private Integer resultId;
    private Integer taskId;
    private Integer observationId;
    public Integer getObservationId() { return observationId; }
    public void setObservationId(Integer observationId) { this.observationId = observationId; }
    private Integer speciesId;
    private String  individualId;
    private BigDecimal score;
    private Integer rankNum;
    private String  annotJson;
    private String  source;
    private LocalDateTime createdAt;
    private String reviewStatus;
    private String reviewBackground;
    private LocalDateTime reviewRequestedAt;
    private String speciesName;
    private String latinName;

    public IdentifyResult() {}

    public Integer getResultId()              { return resultId; }
    public void setResultId(Integer resultId) { this.resultId = resultId; }
    public Integer getTaskId()                { return taskId; }
    public void setTaskId(Integer taskId)    { this.taskId = taskId; }
    public Integer getSpeciesId()             { return speciesId; }
    public void setSpeciesId(Integer speciesId) { this.speciesId = speciesId; }
    public String getIndividualId()           { return individualId; }
    public void setIndividualId(String individualId) { this.individualId = individualId; }
    public BigDecimal getScore()              { return score; }
    public void setScore(BigDecimal score)    { this.score = score; }
    public Integer getRankNum()               { return rankNum; }
    public void setRankNum(Integer rankNum)   { this.rankNum = rankNum; }
    public String getAnnotJson()              { return annotJson; }
    public void setAnnotJson(String annotJson) { this.annotJson = annotJson; }
    public String getSource()                 { return source; }
    public void setSource(String source)      { this.source = source; }
    public LocalDateTime getCreatedAt()       { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }
    public String getReviewBackground() { return reviewBackground; }
    public void setReviewBackground(String reviewBackground) { this.reviewBackground = reviewBackground; }
    public LocalDateTime getReviewRequestedAt() { return reviewRequestedAt; }
    public void setReviewRequestedAt(LocalDateTime reviewRequestedAt) { this.reviewRequestedAt = reviewRequestedAt; }
    public String getSpeciesName() { return speciesName; }
    public void setSpeciesName(String speciesName) { this.speciesName = speciesName; }
    public String getLatinName() { return latinName; }
    public void setLatinName(String latinName) { this.latinName = latinName; }
}
