package com.fci.crm.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.crm.constant.CrmConstants;
import com.fci.crm.dto.MallMemberDtos.AddressSaveCmd;
import com.fci.crm.dto.MallMemberDtos.AddressVO;
import com.fci.crm.dto.MallMemberDtos.CouponWalletItemVO;
import com.fci.crm.dto.MallMemberDtos.MemberProfileVO;
import com.fci.crm.dto.MallMemberDtos.MyPointRecordVO;
import com.fci.crm.entity.Coupon;
import com.fci.crm.entity.CrmMemberAddress;
import com.fci.crm.entity.Member;
import com.fci.crm.entity.MemberCoupon;
import com.fci.crm.entity.MemberLevelConfig;
import com.fci.crm.entity.PointsRecord;
import com.fci.crm.mapper.CouponMapper;
import com.fci.crm.mapper.CrmMemberAddressMapper;
import com.fci.crm.mapper.MemberCouponMapper;
import com.fci.crm.mapper.MemberLevelConfigMapper;
import com.fci.crm.mapper.MemberMapper;
import com.fci.crm.mapper.PointsRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 顾客端会员中心：档案、券包、积分、收货地址簿（C1–C9）。
 */
@Service
@RequiredArgsConstructor
public class MallMemberService {

	private static final int MAX_ADDRESS = 20;

	private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

	private final MemberMapper memberMapper;

	private final MemberLevelConfigMapper levelConfigMapper;

	private final MemberCouponMapper memberCouponMapper;

	private final CouponMapper couponMapper;

	private final PointsRecordMapper pointsRecordMapper;

	private final CrmMemberAddressMapper addressMapper;

	/* ---------------- C1 我的档案 ---------------- */

	public MemberProfileVO profile(long memberId) {
		Member member = requireMember(memberId);
		List<MemberLevelConfig> levels = levelConfigMapper.selectList(Wrappers.<MemberLevelConfig>lambdaQuery()
			.eq(MemberLevelConfig::getStatus, 1)
			.orderByAsc(MemberLevelConfig::getThresholdGrowth));
		MemberLevelConfig current = levels.stream()
			.filter(l -> l.getLevelCode() != null && l.getLevelCode().equals(member.getLevelCode()))
			.findFirst()
			.orElse(null);
		int growth = member.getGrowthValue() == null ? 0 : member.getGrowthValue();
		MemberLevelConfig next = levels.stream()
			.filter(l -> l.getThresholdGrowth() != null && l.getThresholdGrowth() > growth)
			.min((a, b) -> Integer.compare(a.getThresholdGrowth(), b.getThresholdGrowth()))
			.orElse(null);
		MemberProfileVO vo = new MemberProfileVO();
		vo.setMemberId(member.getId());
		vo.setMemberNo(member.getMemberNo());
		vo.setNickname(displayName(member));
		vo.setPhoneMask(maskPhone(member.getPhone()));
		vo.setLevelCode(member.getLevelCode());
		vo.setLevelName(current == null ? member.getLevelCode() : current.getLevelName());
		vo.setDiscountRate(current == null || current.getDiscountRate() == null ? BigDecimal.ONE : current.getDiscountRate());
		vo.setPointsRate(current == null || current.getPointsRate() == null ? BigDecimal.ONE : current.getPointsRate());
		vo.setPointsBalance(member.getPointsBalance() == null ? 0 : member.getPointsBalance());
		vo.setPointsTotal(member.getPointsTotal() == null ? 0 : member.getPointsTotal());
		vo.setGrowthValue(growth);
		if (next == null) {
			vo.setGrowthToNext(0);
			vo.setGrowthPercent(100);
		}
		else {
			int threshold = next.getThresholdGrowth();
			vo.setNextLevelCode(next.getLevelCode());
			vo.setNextLevelName(next.getLevelName());
			vo.setNextThresholdGrowth(threshold);
			vo.setGrowthToNext(Math.max(0, threshold - growth));
			int percent = threshold <= 0 ? 100 : (int) Math.round(growth * 100.0 / threshold);
			vo.setGrowthPercent(Math.max(0, Math.min(100, percent)));
		}
		Long usable = memberCouponMapper.selectCount(Wrappers.<MemberCoupon>lambdaQuery()
			.eq(MemberCoupon::getMemberId, memberId)
			.eq(MemberCoupon::getStatus, CrmConstants.COUPON_UNUSED)
			.ge(MemberCoupon::getValidTo, LocalDateTime.now()));
		vo.setUsableCouponCount(usable == null ? 0 : usable.intValue());
		vo.setCreditScore(member.getCreditScore() == null ? CrmConstants.DEFAULT_CREDIT_SCORE : member.getCreditScore());
		vo.setRegisterTime(member.getRegisterTime());
		return vo;
	}

	/* ---------------- C2 券包 ---------------- */

	public PageResult<CouponWalletItemVO> wallet(long memberId, Integer status, long current, long size) {
		long cur = Math.max(1, current);
		long sz = Math.min(Math.max(1, size), 100);
		Page<MemberCoupon> page = memberCouponMapper.selectPage(new Page<>(cur, sz),
				Wrappers.<MemberCoupon>lambdaQuery()
					.eq(MemberCoupon::getMemberId, memberId)
					.eq(status != null, MemberCoupon::getStatus, status)
					.orderByDesc(MemberCoupon::getId));
		List<MemberCoupon> rows = page.getRecords();
		Map<Long, Coupon> coupons = rows.isEmpty() ? Map.of()
				: couponMapper.selectBatchIds(rows.stream().map(MemberCoupon::getCouponId).distinct().toList())
					.stream()
					.collect(Collectors.toMap(Coupon::getId, Function.identity(), (a, b) -> a));
		List<CouponWalletItemVO> records = rows.stream().map(mc -> {
			Coupon coupon = coupons.get(mc.getCouponId());
			CouponWalletItemVO vo = new CouponWalletItemVO();
			vo.setMemberCouponId(mc.getId());
			vo.setStatus(mc.getStatus());
			vo.setStatusText(walletStatusText(mc.getStatus()));
			vo.setValidToText(validToText(mc.getValidTo()));
			if (coupon != null) {
				vo.setCouponName(coupon.getCouponName());
				vo.setCouponType(coupon.getCouponType());
				vo.setDiscountAmount(coupon.getDiscountAmount());
				vo.setDiscountRate(coupon.getDiscountRate());
				vo.setThresholdAmount(coupon.getThresholdAmount());
				vo.setScopeText(scopeText(coupon));
				String restriction = restrictionText(coupon);
				vo.setRestrictionText(restriction.isEmpty() ? null : restriction);
			}
			return vo;
		}).toList();
		return PageResult.of(records, page.getTotal(), cur, sz);
	}

	/* ---------------- C3 积分流水 ---------------- */

	public PageResult<MyPointRecordVO> points(long memberId, long current, long size) {
		requireMember(memberId);
		long cur = Math.max(1, current);
		long sz = Math.min(Math.max(1, size), 100);
		Page<PointsRecord> page = pointsRecordMapper.selectPage(new Page<>(cur, sz),
				Wrappers.<PointsRecord>lambdaQuery()
					.eq(PointsRecord::getMemberId, memberId)
					.orderByDesc(PointsRecord::getId));
		List<MyPointRecordVO> records = page.getRecords().stream().map(r -> {
			MyPointRecordVO vo = new MyPointRecordVO();
			vo.setId(r.getId());
			vo.setChangeType(r.getChangeType());
			vo.setChangeTypeText(changeTypeText(r.getChangeType()));
			vo.setPointsChange(r.getPointsChange());
			vo.setBeforeBalance(r.getBeforeBalance());
			vo.setAfterBalance(r.getAfterBalance());
			vo.setSource(r.getSource());
			vo.setRefNo(r.getRefNo());
			vo.setRemark(r.getRemark());
			vo.setCreateTime(r.getCreateTime());
			vo.setCreateTimeText(timeText(r.getCreateTime()));
			return vo;
		}).toList();
		return PageResult.of(records, page.getTotal(), cur, sz);
	}

	/* ---------------- C4–C8 地址簿 ---------------- */

	public List<AddressVO> listAddresses(long memberId) {
		return addressMapper.selectList(Wrappers.<CrmMemberAddress>lambdaQuery()
				.eq(CrmMemberAddress::getMemberId, memberId)
				.orderByDesc(CrmMemberAddress::getIsDefault)
				.orderByDesc(CrmMemberAddress::getId))
			.stream()
			.map(this::toAddressVO)
			.toList();
	}

	@Transactional(rollbackFor = Exception.class)
	public Long createAddress(long memberId, AddressSaveCmd cmd) {
		validateAddress(cmd);
		Long count = addressMapper.selectCount(Wrappers.<CrmMemberAddress>lambdaQuery()
			.eq(CrmMemberAddress::getMemberId, memberId));
		if (count != null && count >= MAX_ADDRESS) {
			throw new BizException("ADDR_002", "收货地址数量已达上限（20 条）");
		}
		boolean makeDefault = Boolean.TRUE.equals(cmd.getIsDefault()) || count == null || count == 0;
		if (makeDefault) {
			clearDefault(memberId);
		}
		CrmMemberAddress entity = new CrmMemberAddress();
		entity.setMemberId(memberId);
		applyAddress(entity, cmd);
		entity.setIsDefault(makeDefault ? 1 : 0);
		addressMapper.insert(entity);
		return entity.getId();
	}

	@Transactional(rollbackFor = Exception.class)
	public AddressVO updateAddress(long memberId, long id, AddressSaveCmd cmd) {
		validateAddress(cmd);
		CrmMemberAddress entity = requireAddress(memberId, id);
		if (Boolean.TRUE.equals(cmd.getIsDefault())) {
			clearDefault(memberId);
			entity.setIsDefault(1);
		}
		applyAddress(entity, cmd);
		addressMapper.updateById(entity);
		return toAddressVO(addressMapper.selectById(id));
	}

	@Transactional(rollbackFor = Exception.class)
	public void deleteAddress(long memberId, long id) {
		CrmMemberAddress entity = requireAddress(memberId, id);
		addressMapper.deleteById(id);
		if (entity.getIsDefault() != null && entity.getIsDefault() == 1) {
			CrmMemberAddress latest = addressMapper.selectList(Wrappers.<CrmMemberAddress>lambdaQuery()
					.eq(CrmMemberAddress::getMemberId, memberId)
					.orderByDesc(CrmMemberAddress::getId))
				.stream()
				.findFirst()
				.orElse(null);
			if (latest != null) {
				latest.setIsDefault(1);
				addressMapper.updateById(latest);
			}
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void setDefaultAddress(long memberId, long id) {
		CrmMemberAddress entity = requireAddress(memberId, id);
		clearDefault(memberId);
		entity.setIsDefault(1);
		addressMapper.updateById(entity);
	}

	/**
	 * 内部接口用：会员地址（MembersAddressVO，默认地址在前）。
	 */
	public List<com.fci.crm.dto.MallDtos.MemberAddressVO> addressesApi(long memberId) {
		return listAddresses(memberId).stream().map(a -> {
			com.fci.crm.dto.MallDtos.MemberAddressVO vo = new com.fci.crm.dto.MallDtos.MemberAddressVO();
			vo.setId(a.getId());
			vo.setTag(a.getTag());
			vo.setReceiverName(a.getReceiverName());
			vo.setPhone(a.getPhone());
			vo.setPhoneMask(a.getPhoneMask());
			vo.setDetail(a.getDetail());
			vo.setIsDefault(a.getIsDefault());
			return vo;
		}).toList();
	}

	private CrmMemberAddress requireAddress(long memberId, long id) {
		CrmMemberAddress entity = addressMapper.selectById(id);
		if (entity == null || entity.getMemberId() == null || entity.getMemberId() != memberId) {
			throw new BizException("ADDR_001", "收货地址不存在");
		}
		return entity;
	}

	private void clearDefault(long memberId) {
		addressMapper.update(null, Wrappers.<CrmMemberAddress>lambdaUpdate()
			.eq(CrmMemberAddress::getMemberId, memberId)
			.eq(CrmMemberAddress::getIsDefault, 1)
			.set(CrmMemberAddress::getIsDefault, 0));
	}

	private void validateAddress(AddressSaveCmd cmd) {
		if (cmd == null) {
			throw new BizException(ErrorCode.COMMON_400, "请填写收货信息");
		}
		if (!StringUtils.hasText(cmd.getTag()) || cmd.getTag().trim().length() > 10) {
			cmd.setTag("家");
		}
		if (!StringUtils.hasText(cmd.getReceiverName()) || cmd.getReceiverName().trim().length() < 2
				|| cmd.getReceiverName().trim().length() > 50) {
			throw new BizException(ErrorCode.COMMON_400, "请填写收货人姓名");
		}
		if (!StringUtils.hasText(cmd.getPhone()) || !cmd.getPhone().trim().matches("^1[3-9]\\d{9}$")) {
			throw new BizException(ErrorCode.COMMON_400, "请输入正确的联系电话");
		}
		if (!StringUtils.hasText(cmd.getDetail()) || cmd.getDetail().trim().length() > 255) {
			throw new BizException(ErrorCode.COMMON_400, "请选择或填写收货地址");
		}
	}

	private void applyAddress(CrmMemberAddress entity, AddressSaveCmd cmd) {
		entity.setTag(cmd.getTag().trim());
		entity.setReceiverName(cmd.getReceiverName().trim());
		entity.setReceiverPhone(cmd.getPhone().trim());
		entity.setDetail(cmd.getDetail().trim());
	}

	private AddressVO toAddressVO(CrmMemberAddress entity) {
		AddressVO vo = new AddressVO();
		vo.setId(entity.getId());
		vo.setTag(entity.getTag());
		vo.setReceiverName(entity.getReceiverName());
		vo.setPhone(entity.getReceiverPhone());
		vo.setPhoneMask(maskPhone(entity.getReceiverPhone()));
		vo.setDetail(entity.getDetail());
		vo.setIsDefault(entity.getIsDefault() != null && entity.getIsDefault() == 1);
		return vo;
	}

	/* ---------------- 共用文案 ---------------- */

	private Member requireMember(long memberId) {
		Member member = memberMapper.selectById(memberId);
		if (member == null) {
			throw new BizException("MBR_001", "会员不存在");
		}
		return member;
	}

	private static String displayName(Member member) {
		if (StringUtils.hasText(member.getNickname())) {
			return member.getNickname();
		}
		if (StringUtils.hasText(member.getRealName())) {
			return member.getRealName();
		}
		String no = member.getMemberNo() == null ? "" : member.getMemberNo();
		return "果友" + (no.length() >= 4 ? no.substring(no.length() - 4) : no);
	}

	public static String maskPhone(String phone) {
		if (phone == null || phone.length() < 7) {
			return phone;
		}
		return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
	}

	private static String walletStatusText(Integer status) {
		if (status == null) {
			return "";
		}
		return switch (status) {
			case CrmConstants.COUPON_UNUSED -> "未使用";
			case CrmConstants.COUPON_IN_USE -> "使用中";
			case CrmConstants.COUPON_USED -> "已使用";
			case CrmConstants.COUPON_EXPIRED -> "已过期";
			case CrmConstants.COUPON_ROLLED_BACK -> "已退回";
			default -> "未知";
		};
	}

	private static String changeTypeText(Integer changeType) {
		if (changeType == null) {
			return "积分变动";
		}
		return switch (changeType) {
			case CrmConstants.POINTS_EARN -> "消费获得";
			case CrmConstants.POINTS_REFUND -> "退款扣回";
			case CrmConstants.POINTS_EXCHANGE -> "积分兑换";
			case CrmConstants.POINTS_EXPIRE -> "过期清零";
			case CrmConstants.POINTS_MANUAL -> "人工调整";
			case CrmConstants.POINTS_COMPENSATION -> "赔付赠送";
			default -> "积分变动";
		};
	}

	private static String scopeText(Coupon coupon) {
		StringBuilder sb = new StringBuilder();
		Integer scopeType = coupon.getScopeType();
		if (scopeType == null || scopeType == 1) {
			sb.append("全场通用");
		}
		else if (scopeType == 2) {
			sb.append("指定品类");
		}
		else {
			sb.append("指定商品");
		}
		String limit = coupon.getChannelLimit();
		if (StringUtils.hasText(limit)) {
			boolean hasMini = List.of(limit.split(",")).stream().map(String::trim).anyMatch(c -> c.equalsIgnoreCase("MINI"));
			if (hasMini) {
				sb.append(" · 小程序");
			}
			else {
				sb.append(" · 仅限").append(limit.trim()).append("渠道");
			}
		}
		return sb.toString();
	}

	private static String restrictionText(Coupon coupon) {
		java.util.List<String> parts = new java.util.ArrayList<>();
		if (coupon.getStackable() != null && coupon.getStackable() == 0) {
			parts.add("与会员价互斥，不可叠加");
		}
		String limit = coupon.getChannelLimit();
		if (StringUtils.hasText(limit)) {
			boolean hasMini = List.of(limit.split(",")).stream().map(String::trim).anyMatch(c -> c.equalsIgnoreCase("MINI"));
			if (!hasMini) {
				parts.add("仅限小程序渠道使用");
			}
		}
		return String.join("；", parts);
	}

	private static String validToText(LocalDateTime validTo) {
		if (validTo == null) {
			return "";
		}
		if (validTo.getYear() == LocalDate.now().getYear()) {
			return String.format("有效期至 %02d-%02d", validTo.getMonthValue(), validTo.getDayOfMonth());
		}
		return String.format("有效期至 %04d-%02d-%02d", validTo.getYear(), validTo.getMonthValue(), validTo.getDayOfMonth());
	}

	public static String timeText(LocalDateTime time) {
		if (time == null) {
			return "";
		}
		LocalDate today = LocalDate.now();
		String hm = time.format(HM);
		if (time.toLocalDate().equals(today)) {
			return "今天 " + hm;
		}
		if (time.toLocalDate().equals(today.minusDays(1))) {
			return "昨天 " + hm;
		}
		if (time.getYear() == today.getYear()) {
			return String.format("%02d-%02d %s", time.getMonthValue(), time.getDayOfMonth(), hm);
		}
		return String.format("%04d-%02d-%02d %s", time.getYear(), time.getMonthValue(), time.getDayOfMonth(), hm);
	}

	public static BigDecimal round2(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP);
	}
}