package com.fci.employee.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;

/**
 * 通用分页查询基类，与 pig 的 current/size 分页口径保持一致。
 *
 * @author employee-system
 */
@Data
public class PageQuery {

	private long current = 1;

	private long size = 10;

	/**
	 * 转换为 MyBatis-Plus 分页对象
	 * @param <T> 记录类型
	 * @return 分页对象
	 */
	public <T> Page<T> toPage() {
		return new Page<>(current, size);
	}

}