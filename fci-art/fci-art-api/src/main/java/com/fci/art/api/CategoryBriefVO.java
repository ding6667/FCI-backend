package com.fci.art.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 商品分类简报（顾客端分类 chips）。
 */
@Data
@Schema(description = "分类简报")
public class CategoryBriefVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	private Long categoryId;

	private String categoryName;

	private Long parentId;

	private Integer sortOrder;

}