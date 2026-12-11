package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 陈列位保存入参（BR-11，UC-ART-005/UC-STK-003 拣货路径与上架协同）。
 *
 * @author fci
 */
@Data
@Schema(description = "陈列位保存入参")
public class ShelfPositionSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "陈列位ID，空为新建", example = "1")
	private Long id;

	@NotNull(message = "门店ID不能为空")
	@Schema(description = "门店ID（逻辑外键，TODO(STORE 门店域)校验）", example = "1")
	private Long storeId;

	@Schema(description = "绑定SKU，空为空位", example = "1")
	private Long skuId;

	@NotBlank(message = "陈列位编码不能为空")
	@Schema(description = "陈列位编码，如 A01-2-3，全局唯一", example = "A01-2-3")
	private String positionCode;

	@NotBlank(message = "库区/卖区不能为空")
	@Schema(description = "库区/卖区", example = "水果卖区")
	private String areaCode;

	@NotBlank(message = "货架号不能为空")
	@Schema(description = "货架号", example = "A01")
	private String shelfNo;

	@Schema(description = "层号", example = "2", defaultValue = "1")
	private Integer layerNo;

	@Schema(description = "列号", example = "3", defaultValue = "1")
	private Integer columnNo;

	@Schema(description = "温区：常温/风幕柜/冷柜", example = "风幕柜")
	private String tempZone;

	@Schema(description = "标准陈列量kg", example = "20.000")
	private BigDecimal capacity;

	@Schema(description = "状态：0-停用 1-已绑定 2-空位", example = "2")
	private Integer status;

}
