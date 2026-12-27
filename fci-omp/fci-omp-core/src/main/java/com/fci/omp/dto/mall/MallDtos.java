package com.fci.omp.dto.mall;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 顾客端线上商城出入参（O1–O7、O10）。
 */
public final class MallDtos {

	private MallDtos() {
	}

	@Data
	@Schema(description = "商品卡片（顾客端通用）")
	public static class ProductCardVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long skuId;

		private Long storeId;

		private String storeName;

		private Boolean pickupOnly;

		private String name;

		private String en;

		private String iconKey;

		@Schema(description = "商品展示图地址（art_product.main_image_url，经 OMP 静态资源 /m/res/** 提供；为空时前端回退 iconKey SVG）")
		private String imageUrl;

		private Long categoryId;

		private String categoryName;

		private String spec;

		private String unit;

		private Boolean loose;

		private String pinyin;

		private String grade;

		private String origin;

		private String desc;

		private BigDecimal listPrice;

		private BigDecimal dealPrice;

		private Integer dealPriceType;

		private Boolean nearExpiry;

		private BigDecimal memberPrice;

		private String badgeText;

		private String badgeType;

		private String batchNo;

		private Integer remainingDays;

		private BigDecimal sellableQty;

		private ProductMetaVO meta;

	}

	@Data
	@Schema(description = "商品展示元数据（问果/鲜报用）")
	public static class ProductMetaVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private BigDecimal vcMg;

		private String aiTag;

		private String aiWhy;

		private String arriveTime;

		private Boolean season;

		private Boolean fresh;

	}

	@Data
	@Schema(description = "商品详情 = 卡片 + 价格说明 + 小字说明")
	public static class ProductDetailVO extends ProductCardVO {

		@Serial
		private static final long serialVersionUID = 1L;

		private String priceNote;

		private String finePrint;

	}

	@Data
	@Schema(description = "分类 chip（带商品数量）")
	public static class CategoryChipVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long categoryId;

		private String categoryName;

		private Integer count;

	}

	@Data
	@Schema(description = "门店简报（顾客端）")
	public static class MallStoreVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long storeId;

		private String storeName;

		private String address;

		private String businessHours;

		private Boolean supportsDelivery;

		private Boolean supportsPickup;

		private String distanceText;

		private Boolean isDefault;

	}

	@Data
	@Schema(description = "首页头茬 hero")
	public static class HeroVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long skuId;

		private String kicker;

		private String title;

		private String desc;

		private BigDecimal price;

		private String unit;

		private String stampText;

	}

	@Data
	@Schema(description = "AI 今日鲜报基础数据")
	public static class FreshBriefVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String weatherText;

		private Integer todayBatchCount;

		private List<String> arrivedNames;

		private List<String> seasonNames;

		private Integer totalSku;

		private String defaultBatchNo;

	}

	@Data
	@Schema(description = "首页聚合")
	public static class MallHomeVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private MallStoreVO store;

		private HeroVO hero;

		private List<CategoryChipVO> categories;

		private List<ProductCardVO> products;

		private HomeMetaVO meta;

		private FreshBriefVO fresh;

	}

	@Data
	@Schema(description = "首页元信息")
	public static class HomeMetaVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Integer count;

		private String arriveText;

	}

	@Data
	@Schema(description = "购物袋条目")
	public static class CartItemVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long itemId;

		private BigDecimal qty;

		private ProductCardVO sku;

	}

	@Data
	@Schema(description = "购物袋")
	public static class CartVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private List<CartItemVO> items;

		private Integer invalidCount;

	}

	@Data
	@Schema(description = "加入购物袋入参")
	public static class CartAddCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long storeId;

		private Long skuId;

		private BigDecimal qty;

	}

	@Data
	@Schema(description = "加入购物袋结果")
	public static class CartAddVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long itemId;

		private Long skuId;

		private BigDecimal qty;

		private Boolean created;

		private Boolean capped;

	}

	@Data
	@Schema(description = "修改购物袋数量入参")
	public static class CartUpdateCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private BigDecimal qty;

	}

	@Data
	@Schema(description = "我的评价条目（O8）")
	public static class MyReviewVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long id;

		private Long skuId;

		private String skuName;

		private String iconKey;

		private String storeName;

		private Integer scoreQuality;

		private Integer scoreDelivery;

		private Integer scoreService;

		private String content;

		private String issueType;

		private String issueTypeText;

		private String replyContent;

		private String createTimeText;

	}

	@Data
	@Schema(description = "提交评价入参（O9）")
	public static class ReviewCreateCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String orderNo;

		private Long orderItemId;

		private Long skuId;

		private Long storeId;

		private Integer scoreQuality;

		private Integer scoreDelivery;

		private Integer scoreService;

		private String content;

		private String issueType;

	}

}