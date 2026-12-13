package com.senzhi.common.result;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 批量操作结果：成功数 + 失败明细
 * 用于批量删除、批量关联物种等场景，前端据此展示“成功 N 条 / 失败 M 条 + 原因”。
 *
 * <p>解决的问题：批量接口不能因为一条失败就整体回滚或整体报错，
 * 需要“部分成功 + 逐条失败原因”；若只返回一个总数，前端无法告知用户哪几条失败。</p>
 *
 * <p>链路位置：Service 在循环处理每条记录时调用 success()/fail() 累加，
 * Controller 把本对象放进 Result.data 返回前端。</p>
 *
 * <p>字段含义：successCount 成功条数；failedItems 失败明细列表（每条含 id 与原因）。
 * 本类不含 code 字段，整体成败仍看外层 Result.code（0=成功，
 * 只要接口本身正常执行完毕就应返回 0，部分失败通过 failedItems 表达）。</p>
 *
 * @author 森知团队
 */
public class BatchResult implements Serializable {

    /** 成功处理的条数，由 success() 累加 */
    private int successCount;
    /** 失败明细，初始为空列表（非 null），便于前端直接遍历 */
    private List<Item> failedItems = new ArrayList<Item>();

    /**
     * 记录一条成功，成功计数 +1。
     */
    public void success() {
        this.successCount++;
    }

    /**
     * 记录一条失败明细，不抛异常、不中断后续处理。
     *
     * @param id     失败记录的 id，便于前端定位与重试
     * @param reason 失败原因（如“物种不存在”），直接展示给用户
     */
    public void fail(Integer id, String reason) {
        this.failedItems.add(new Item(id, reason));
    }

    /** @return 成功条数 */
    public int getSuccessCount() { return successCount; }
    /** @param successCount 成功条数 */
    public void setSuccessCount(int successCount) { this.successCount = successCount; }
    /** @return 失败明细列表，不会为 null */
    public List<Item> getFailedItems() { return failedItems; }
    /** @param failedItems 失败明细列表 */
    public void setFailedItems(List<Item> failedItems) { this.failedItems = failedItems; }

    /** 单条失败信息 */
    /**
     * 单条失败信息
     *
     * <p>只承载“哪条记录 + 为什么失败”，序列化后形如 {id: 12, reason: "..."}。</p>
     */
    public static class Item implements Serializable {
        /** 失败记录的主键 id */
        private Integer id;
        /** 失败原因文案 */
        private String reason;

        /**
         * 无参构造。供 Jackson 反序列化使用。
         */
        public Item() { }
        /**
         * 全参构造。
         *
         * @param id     失败记录的 id
         * @param reason 失败原因
         */
        public Item(Integer id, String reason) { this.id = id; this.reason = reason; }

        /** @return 失败记录的 id */
        public Integer getId() { return id; }
        /** @param id 失败记录的 id */
        public void setId(Integer id) { this.id = id; }
        /** @return 失败原因 */
        public String getReason() { return reason; }
        /** @param reason 失败原因 */
        public void setReason(String reason) { this.reason = reason; }
    }
}
