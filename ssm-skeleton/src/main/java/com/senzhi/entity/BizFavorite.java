package com.senzhi.entity;

import java.time.LocalDateTime;

/** 物种收藏实体 —— 对应 biz_favorite 表 */
// 用途：记录“用户收藏物种档案”的多对多关系，用于我的收藏列表。
// 注意：无展示扩展字段，所有字段均对应 biz_favorite 表列。
// 作者：森知团队
public class BizFavorite {
    // 收藏记录主键，自增
    private Integer id;
    // 收藏人 ID，对应 sys_user.user_id
    private Integer userId;
    // 被收藏的物种 ID，对应 biz_species.species_id
    private Integer speciesId;
    // 收藏时间（LocalDateTime，精确到秒）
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
