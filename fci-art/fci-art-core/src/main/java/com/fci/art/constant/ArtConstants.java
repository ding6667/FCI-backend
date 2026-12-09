package com.fci.art.constant;

/**
 * 商品与定价域常量：SPU/SKU 四态状态机、价格方案与促销状态、业务规则编码
 * （SCM 设计文档 §2.2、错误码字典 ART_001~ART_010）。
 *
 * @author fci
 */
public final class ArtConstants {

	private ArtConstants() {
	}

	/** 商品/SKU 状态：0-草稿 1-在库 2-销售中 3-已下架。 */
	public static final byte STATUS_DRAFT = 0;

	public static final byte STATUS_IN_STOCK = 1;

	public static final byte STATUS_ON_SALE = 2;

	public static final byte STATUS_OFF_SHELF = 3;

	/** 分类状态：0-停用 1-启用。 */
	public static final byte CATEGORY_DISABLED = 0;

	public static final byte CATEGORY_ENABLED = 1;

	/** 计量方式：1-散称按重 2-计件（BR-02 净重=毛重-皮重）。 */
	public static final byte WEIGH_TYPE_BY_WEIGHT = 1;

	public static final byte WEIGH_TYPE_BY_PIECE = 2;

	/** 价格类型：1-门店标价 2-会员价 3-活动价 4-临期折价。 */
	public static final byte PRICE_TYPE_STORE = 1;

	public static final byte PRICE_TYPE_MEMBER = 2;

	public static final byte PRICE_TYPE_ACTIVITY = 3;

	public static final byte PRICE_TYPE_NEAR_EXPIRY = 4;

	/** 价格方案状态：0-停用 1-生效 2-待生效 3-已过期。 */
	public static final byte PRICE_PLAN_DISABLED = 0;

	public static final byte PRICE_PLAN_ACTIVE = 1;

	public static final byte PRICE_PLAN_PENDING = 2;

	public static final byte PRICE_PLAN_EXPIRED = 3;

	/** 促销状态：0-草稿 1-待开始 2-进行中 3-已结束 4-已终止。 */
	public static final byte PROMO_DRAFT = 0;

	public static final byte PROMO_PENDING = 1;

	public static final byte PROMO_RUNNING = 2;

	public static final byte PROMO_ENDED = 3;

	public static final byte PROMO_STOPPED = 4;

	/** 陈列位状态：0-停用 1-已绑定 2-空位。 */
	public static final byte SHELF_DISABLED = 0;

	public static final byte SHELF_BOUND = 1;

	public static final byte SHELF_EMPTY = 2;

	/** 实测定级等级（BR-08）。 */
	public static final String GRADE_OUT = "等外";

	/** 错误码（错误码字典 ART_001~ART_010）。 */
	public static final String ERR_CATEGORY_CODE_EXISTS = "ART_001";

	public static final String ERR_CATEGORY_TREE_INVALID = "ART_002";

	public static final String ERR_PRODUCT_CODE_EXISTS = "ART_003";

	public static final String ERR_PRODUCT_STATUS_INVALID = "ART_004";

	public static final String ERR_SKU_CODE_EXISTS = "ART_005";

	public static final String ERR_PRICE_BELOW_COST = "ART_006";

	public static final String ERR_PRICE_PLAN_INVALID = "ART_007";

	public static final String ERR_NOT_SELLABLE = "ART_008";

	public static final String ERR_PROMO_STATUS_INVALID = "ART_009";

	public static final String ERR_SHELF_POSITION_EXISTS = "ART_010";

}
