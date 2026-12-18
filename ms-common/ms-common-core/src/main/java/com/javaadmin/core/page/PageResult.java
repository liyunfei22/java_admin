package com.javaadmin.core.page;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 分页返回结构（与 MyBatis-Plus 的 IPage 解耦，对外统一）。
 * <p>学什么：实体/存储层结构（IPage、Entity）不直接出网——对外契约（VO/PageResult）
 * 独立成层，未来换 ORM 或加字段都不影响接口稳定性。
 */
@Getter
@Setter
@NoArgsConstructor
public class PageResult<T> implements Serializable {

    private List<T> records;
    private long total;
    private long pageNum;
    private long pageSize;

    public static <T> PageResult<T> of(List<T> records, long total, long pageNum, long pageSize) {
        PageResult<T> result = new PageResult<>();
        result.setRecords(records);
        result.setTotal(total);
        result.setPageNum(pageNum);
        result.setPageSize(pageSize);
        return result;
    }
}