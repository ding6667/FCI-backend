package com.fci.common.api;

import lombok.Data;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/** 全项目统一分页查询基类，current 从 1 起计数。 */
@Data
public class PageQuery {
    private long current = 1;
    private long size = 10;
    public Pageable toPageable() {
        return PageRequest.of((int) Math.max(current - 1, 0), (int) (size <= 0 ? 10 : size));
    }
}