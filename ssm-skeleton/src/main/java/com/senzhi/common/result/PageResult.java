package com.senzhi.common.result;

import java.io.Serializable;
import java.util.List;

/**
 * 统一分页返回
 *
 * <p>解决的问题：分页接口若直接返回 List，前端拿不到总数就没法渲染分页条；
 * 若各接口自己拼 total/pageNum 字段，字段名又不统一。本类固定五个字段，
 * 作为 Result.data 的载荷统一返回。</p>
 *
 * <p>链路位置：Service 层先调用 PageHelper.startPage(pageNum, pageSize)，
 * 紧接着执行 select 得到 List；Controller 用 BaseController#toPage 把该 List
 * 包成本类型，再放进 Result 返回前端。</p>
 *
 * <p>字段含义：total 总记录数；pageNum 当前页码（从 1 开始）；
 * pageSize 每页条数；pages 总页数；list 当前页数据。
 * 本类不含 code 字段，成败判断看外层 Result.code（0=成功）。</p>
 *
 * @param <T> 当前页元素类型
 * @author 森知团队
 */
public class PageResult<T> implements Serializable {
    /** 总记录数（满足条件的全部条数，不是当前页条数） */
    private long total;       // 总条数
    /** 当前页码，从 1 开始 */
    private int  pageNum;     // 当前页
    /** 每页条数 */
    private int  pageSize;    // 每页条数
    /** 总页数，由 PageHelper 按 total/pageSize 向上取整算出 */
    private int  pages;       // 总页数
    /** 当前页的数据列表，可能为空列表但不会为 null（取决于上游查询） */
    private List<T> list;

    /**
     * 无参构造。供 Jackson 反序列化使用。
     */
    public PageResult() {}
    /**
     * 全参构造。一般在 BaseController#toPage 中由 PageInfo 转换而来。
     *
     * @param total    总记录数
     * @param pageNum  当前页码，从 1 开始
     * @param pageSize 每页条数
     * @param pages    总页数
     * @param list     当前页数据
     */
    public PageResult(long total, int pageNum, int pageSize, int pages, List<T> list) {
        this.total = total; this.pageNum = pageNum; this.pageSize = pageSize;
        this.pages = pages; this.list = list;
    }

    // getter/setter
    /** @return 总记录数 */
    public long getTotal() { return total; }
    /** @param total 总记录数 */
    public void setTotal(long total) { this.total = total; }
    /** @return 当前页码，从 1 开始 */
    public int getPageNum() { return pageNum; }
    /** @param pageNum 当前页码，从 1 开始 */
    public void setPageNum(int pageNum) { this.pageNum = pageNum; }
    /** @return 每页条数 */
    public int getPageSize() { return pageSize; }
    /** @param pageSize 每页条数 */
    public void setPageSize(int pageSize) { this.pageSize = pageSize; }
    /** @return 总页数 */
    public int getPages() { return pages; }
    /** @param pages 总页数 */
    public void setPages(int pages) { this.pages = pages; }
    /** @return 当前页数据列表 */
    public List<T> getList() { return list; }
    /** @param list 当前页数据列表 */
    public void setList(List<T> list) { this.list = list; }
}
