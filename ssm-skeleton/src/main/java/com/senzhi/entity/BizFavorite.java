package com.senzhi.entity;

import java.time.LocalDateTime;

/** 物种收藏实体 —— 对应 biz_favorite 表 */
public class BizFavorite {
    private Integer id;
    private Integer userId;
    private Integer speciesId;
    private LocalDateTime createdAt;

    public BizFavorite() {}

    public Integer getId()              { return id; }
    public void setId(Integer id)       { this.id = id; }
    public Integer getUserId()          { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public Integer getSpeciesId()       { return speciesId; }
    public void setSpeciesId(Integer speciesId) { this.speciesId = speciesId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
