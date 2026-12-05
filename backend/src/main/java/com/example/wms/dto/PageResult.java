package com.example.wms.dto;

import java.util.List;

/**
 * 分页结果：对齐前端契约 { records, total, pageNum, pageSize, pages }。
 * 构造时统一钳制 pageNum/pageSize，避免响应体出现 pageSize=0 或 pages=Long.MAX_VALUE。
 */
public class PageResult<T> {
    public static final int MAX_PAGE_SIZE = 200;

    private List<T> records;
    private long total;
    private int pageNum;
    private int pageSize;
    private long pages;

    public PageResult(List<T> records, long total, int pageNum, int pageSize) {
        this.records = records;
        this.total = total;
        this.pageNum = clampPageNum(pageNum);
        this.pageSize = clampPageSize(pageSize);
        this.pages = this.total == 0 ? 1 : (long) Math.ceil((double) this.total / this.pageSize);
    }

    public static int clampPageNum(int pageNum) {
        return Math.max(1, pageNum);
    }

    public static int clampPageSize(int pageSize) {
        return Math.min(MAX_PAGE_SIZE, Math.max(1, pageSize));
    }

    public List<T> getRecords() { return records; }
    public void setRecords(List<T> records) { this.records = records; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public int getPageNum() { return pageNum; }
    public void setPageNum(int pageNum) { this.pageNum = pageNum; }
    public int getPageSize() { return pageSize; }
    public void setPageSize(int pageSize) { this.pageSize = pageSize; }
    public long getPages() { return pages; }
    public void setPages(long pages) { this.pages = pages; }
}
