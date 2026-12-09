package com.fci.art.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 果品分级标准（BR-08 实测定级参考，供 fci-pur 验收定级消费）。
 *
 * <p>当前数据源为品类下 SKU/商品档案中维护的等级枚举，接口形态预留区间扩展。</p>
 *
 * @author fci
 */
@Data
@Schema(description = "果品分级标准")
public class GradeStandardVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "分类ID", example = "12")
	private Long categoryId;

	@Schema(description = "等级（枚举：A B C 等外）", example = "A")
	private String grade;

	@Schema(description = "等级说明", example = "果径≥70mm 且糖度≥14")
	private String description;

}
