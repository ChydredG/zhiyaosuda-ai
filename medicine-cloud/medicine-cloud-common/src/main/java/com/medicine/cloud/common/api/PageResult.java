package com.medicine.cloud.common.api;

import java.util.Collections;
import java.util.List;

public class PageResult<T> {
    private long current;
    private long size;
    private long total;
    private long pages;
    private List<T> records = Collections.emptyList();

    public PageResult() {
    }

    public PageResult(long current, long size, long total, List<T> records) {
        this.current = current;
        this.size = size;
        this.total = total;
        this.pages = size == 0 ? 0 : (total + size - 1) / size;
        this.records = records;
    }

    public long getCurrent() { return current; }
    public void setCurrent(long current) { this.current = current; }
    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public long getPages() { return pages; }
    public void setPages(long pages) { this.pages = pages; }
    public List<T> getRecords() { return records; }
    public void setRecords(List<T> records) { this.records = records; }
}
