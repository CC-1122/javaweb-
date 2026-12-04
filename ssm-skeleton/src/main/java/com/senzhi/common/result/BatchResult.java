package com.senzhi.common.result;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 批量操作结果：成功数 + 失败明细
 * 用于批量删除、批量关联物种等场景，前端据此展示“成功 N 条 / 失败 M 条 + 原因”。
 */
public class BatchResult implements Serializable {

    private int successCount;
    private List<Item> failedItems = new ArrayList<Item>();

    public void success() {
        this.successCount++;
    }

    public void fail(Integer id, String reason) {
        this.failedItems.add(new Item(id, reason));
    }

    public int getSuccessCount() { return successCount; }
    public void setSuccessCount(int successCount) { this.successCount = successCount; }
    public List<Item> getFailedItems() { return failedItems; }
    public void setFailedItems(List<Item> failedItems) { this.failedItems = failedItems; }

    /** 单条失败信息 */
    public static class Item implements Serializable {
        private Integer id;
        private String reason;

        public Item() { }
        public Item(Integer id, String reason) { this.id = id; this.reason = reason; }

        public Integer getId() { return id; }
        public void setId(Integer id) { this.id = id; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
