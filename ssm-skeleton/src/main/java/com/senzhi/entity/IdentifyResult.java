package com.senzhi.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 识别结果实体 —— 对应 identify_result 表 */
// 用途：一次识别任务返回的候选物种结果（按置信度排序，一条结果一个候选）。
// 注意：observationId、speciesName、latinName 为展示扩展字段（回写/联表填充），其余字段均对应 identify_result 表列。
// 作者：森知团队
public class IdentifyResult {
    // 识别结果主键，自增
    private Integer resultId;
    // 所属识别任务 ID，对应 identify_task.task_id
    private Integer taskId;
    // 识别出的物种 ID，对应 biz_species.species_id；未识别出时为空
    private Integer speciesId;
    // 个体编号/计数结果（如“个体#3”，无人机计数时为数量）
    private String  individualId;
    // 置信度得分，取值 0~1 的小数（保留 4 位，如 0.9231）
    private BigDecimal score;
    // 候选排名，1 表示最可能的结论
    private Integer rankNum;
    // 标注信息 JSON（目标框坐标、计数框等，供前端画框）
    private String  annotJson;
    // 识别来源/模型标识（默认 MOCK 表示演示数据）
    private String  source;
    // 生成时间（LocalDateTime）
    private LocalDateTime createdAt;
    // 人工复核状态：NOT_REQUESTED（未申请）/ PENDING（待复核）/ COMPLETED（已复核）
    private String reviewStatus;
    // 用户申请复核时填写的背景说明（长文本）
    private String reviewBackground;
    // 申请复核时间，未申请时为空
    private LocalDateTime reviewRequestedAt;
    // 展示扩展字段：识别结果回写生成的观察记录 ID，由 Service 层填充，非表字段
    private Integer observationId;
    public Integer getObservationId() { return observationId; }
    public void setObservationId(Integer observationId) { this.observationId = observationId; }
    // 展示扩展字段：物种中文名，联表 biz_species 填充
    private String speciesName;
    // 展示扩展字段：物种拉丁学名，联表 biz_species 填充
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
