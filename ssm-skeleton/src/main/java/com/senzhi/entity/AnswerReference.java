package com.senzhi.entity;

/** 回答引用实体 —— 对应 answer_reference 表 */
// 用途：记录 AI 回答所引用的外部资料，供前端展示“参考来源”。
// 注意：无展示扩展字段，所有字段均对应 answer_reference 表列。
// 作者：森知团队
public class AnswerReference {
    // 引用记录主键，自增
    private Integer refId;
    // 所属消息 ID，对应 chat_message.msg_id
    private Integer msgId;
    // 引用对象类型：SPECIES（物种档案）/ KNOWLEDGE（知识条目）/ ARTICLE（文章）
    private String  refType;
    // 被引用对象的主键值，需与 refType 联合解读（如 refType=SPECIES 时为 biz_species.species_id）
    private Integer refIdValue;
    // 引用说明/摘要，展示在回答末尾的来源卡片上
    private String  note;

    public AnswerReference() {}

    public Integer getRefId()                   { return refId; }
    public void setRefId(Integer refId)        { this.refId = refId; }
    public Integer getMsgId()                  { return msgId; }
    public void setMsgId(Integer msgId)        { this.msgId = msgId; }
    public String getRefType()                 { return refType; }
    public void setRefType(String refType)     { this.refType = refType; }
    public Integer getRefIdValue()             { return refIdValue; }
    public void setRefIdValue(Integer refIdValue) { this.refIdValue = refIdValue; }
    public String getNote()                    { return note; }
    public void setNote(String note)           { this.note = note; }
}
