package com.senzhi.entity;

/** 回答引用实体 —— 对应 answer_reference 表 */
public class AnswerReference {
    private Integer refId;
    private Integer msgId;
    private String  refType;
    private Integer refIdValue;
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
