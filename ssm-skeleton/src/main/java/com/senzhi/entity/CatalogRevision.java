package com.senzhi.entity;

import java.time.LocalDateTime;

/** Expert proposal and its recorded review decision. Null patch fields mean unchanged. */
public class CatalogRevision {
    private Integer revisionId;
    private Integer speciesId;
    private String speciesName;
    private Integer baseVersion;
    private Integer proposerId;
    private String habitat;
    private String morphology;
    private String description;
    private String protection;
    private String source;
    private String status;
    private Integer reviewerId;
    private String decisionNote;
    private LocalDateTime submittedAt;
    private LocalDateTime decidedAt;

    public Integer getRevisionId() { return revisionId; }
    public void setRevisionId(Integer revisionId) { this.revisionId = revisionId; }
    public Integer getSpeciesId() { return speciesId; }
    public void setSpeciesId(Integer speciesId) { this.speciesId = speciesId; }
    public String getSpeciesName() { return speciesName; }
    public void setSpeciesName(String speciesName) { this.speciesName = speciesName; }
    public Integer getBaseVersion() { return baseVersion; }
    public void setBaseVersion(Integer baseVersion) { this.baseVersion = baseVersion; }
    public Integer getProposerId() { return proposerId; }
    public void setProposerId(Integer proposerId) { this.proposerId = proposerId; }
    public String getHabitat() { return habitat; }
    public void setHabitat(String habitat) { this.habitat = habitat; }
    public String getMorphology() { return morphology; }
    public void setMorphology(String morphology) { this.morphology = morphology; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getProtection() { return protection; }
    public void setProtection(String protection) { this.protection = protection; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getReviewerId() { return reviewerId; }
    public void setReviewerId(Integer reviewerId) { this.reviewerId = reviewerId; }
    public String getDecisionNote() { return decisionNote; }
    public void setDecisionNote(String decisionNote) { this.decisionNote = decisionNote; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    public LocalDateTime getDecidedAt() { return decidedAt; }
    public void setDecidedAt(LocalDateTime decidedAt) { this.decidedAt = decidedAt; }
}
