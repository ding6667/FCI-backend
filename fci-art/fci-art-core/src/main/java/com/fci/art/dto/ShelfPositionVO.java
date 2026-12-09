package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 陈列位视图。
 *
 * @author fci
 */
@Data
@Schema(description = "陈列位")
public class ShelfPositionVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "陈列位ID", example = "1")
	private Long id;

	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@Schema(description = "绑定SKU，空为空位", example = "1")
	private Long skuId;

	@Schema(description = "SKU 名称", example = "智利车厘子 JJ级 500g")
	private String skuName;

	@Schema(description = "陈列位编码", example = "A01-2-3")
	private String positionCode;

	@Schema(description = "库区/卖区", example = "水果卖区")
	private String areaCode;

	@Schema(description = "货架号", example = "A01")
	private String shelfNo;

	@Schema(description = "层号", example = "2")
	private Integer layerNo;

	@Schema(description = "列号", example = "3")
	private Integer columnNo;

	@Schema(description = "温区", example = "风幕柜")
	private String tempZone;

	@Schema(description = "标准陈列量kg", example = "20.000")
	private BigDecimal capacity;

	@Schema(description = "最近绑定时间")
	private Instant bindTime;

	@Schema(description = "状态：0-停用 1-已绑定 2-空位", example = "2")
	private Byte status;

	@Schema(description = "创建时间")
	private Instant createTime;

}
