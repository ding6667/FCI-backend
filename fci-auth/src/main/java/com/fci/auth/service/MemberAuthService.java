package com.fci.auth.service;

import com.fci.auth.dto.MemberAuthDtos.MemberLoginCmd;
import com.fci.auth.dto.MemberAuthDtos.MemberLoginVO;
import com.fci.auth.dto.MemberAuthDtos.MemberRefreshCmd;
import com.fci.auth.dto.MemberAuthDtos.MemberRegisterCmd;
import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.crm.api.RemoteCrmService;
import com.fci.crm.dto.CouponDtos.CouponIssueCmd;
import com.fci.crm.dto.MallDtos.MemberBriefVO;
import com.fci.security.jwt.JwtProperties;
import com.fci.security.jwt.JwtTokenService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * 顾客端会员认证：短信验证码登录、注册（含新人券）、刷新令牌、登出。
 */
@Service
public class MemberAuthService {

    private static final Logger log = LoggerFactory.getLogger(MemberAuthService.class);

    private static final String REFRESH_KEY_PREFIX = "fci:auth:mall:refresh:";
    private static final Duration REFRESH_TTL = Duration.ofDays(14);

    private final RemoteCrmService remoteCrmService;
    private final MemberSmsCodeService smsCodeService;
    private final JwtTokenService jwtTokenService;
    private final JwtProperties jwtProperties;
    private final StringRedisTemplate redisTemplate;
    private final List<Long> newcomerCouponIds;

    public MemberAuthService(RemoteCrmService remoteCrmService, MemberSmsCodeService smsCodeService,
                             JwtTokenService jwtTokenService, JwtProperties jwtProperties,
                             StringRedisTemplate redisTemplate,
                             @Value("${fci.auth.mall.newcomer-coupon-ids:}") String newcomerCouponIds) {
        this.remoteCrmService = remoteCrmService;
        this.smsCodeService = smsCodeService;
        this.jwtTokenService = jwtTokenService;
        this.jwtProperties = jwtProperties;
        this.redisTemplate = redisTemplate;
        this.newcomerCouponIds = parseIds(newcomerCouponIds);
    }

    public MemberLoginVO login(MemberLoginCmd cmd) {
        String phone = trim(cmd.phone());
        MemberSmsCodeService.validatePhone(phone);
        if (cmd.code() == null || !cmd.code().trim().matches("^\\d{6}$")) {
            throw new BizException(ErrorCode.COMMON_400, "请输入 6 位验证码");
        }
        smsCodeService.verify(MemberSmsCodeService.SCENE_LOGIN, phone, cmd.code());
        MemberBriefVO brief = unwrap(remoteCrmService.memberByPhone(phone), "查询会员");
        if (brief == null || brief.getMemberId() == null) {
            throw new BizException("AUTH_M_001", "该手机号尚未注册，请先注册会员");
        }
        if (brief.getStatus() == null || brief.getStatus() != 1) {
            throw new BizException("MBR_005", "您的账户已被限制，请联系客服");
        }
        return issueTokens(brief);
    }

    public MemberLoginVO register(MemberRegisterCmd cmd) {
        if (!Boolean.TRUE.equals(cmd.agreed())) {
            throw new BizException("AUTH_M_007", "请先阅读并同意用户协议");
        }
        String nickname = cmd.nickname() == null ? "" : cmd.nickname().trim();
        if (nickname.isEmpty() || nickname.length() > 50) {
            throw new BizException("AUTH_M_008", "昵称需在 1–50 字之间");
        }
        String phone = trim(cmd.phone());
        MemberSmsCodeService.validatePhone(phone);
        if (cmd.code() == null || !cmd.code().trim().matches("^\\d{6}$")) {
            throw new BizException(ErrorCode.COMMON_400, "请输入 6 位验证码");
        }
        smsCodeService.verify(MemberSmsCodeService.SCENE_REGISTER, phone, cmd.code());

        com.fci.crm.dto.MemberDtos.MemberRegisterCmd crmCmd = new com.fci.crm.dto.MemberDtos.MemberRegisterCmd();
        crmCmd.setPhone(phone);
        crmCmd.setNickname(nickname);
        crmCmd.setRegisterChannel("MP");
        MemberBriefVO brief = unwrap(remoteCrmService.registerMember(crmCmd), "会员注册");
        if (brief == null || brief.getMemberId() == null) {
            throw new BizException(ErrorCode.COMMON_500, "会员注册失败");
        }
        issueNewcomerCoupons(brief.getMemberId());
        return issueTokens(brief);
    }

    public MemberLoginVO refresh(MemberRefreshCmd cmd) {
        String token = trim(cmd.refreshToken());
        if (token.isEmpty()) {
            throw new BizException(ErrorCode.AUTH_004);
        }
        String memberId = redisTemplate.opsForValue().get(REFRESH_KEY_PREFIX + token);
        if (memberId == null || memberId.isBlank()) {
            throw new BizException(ErrorCode.AUTH_004);
        }
        MemberBriefVO brief;
        try {
            brief = unwrap(remoteCrmService.memberBrief(Long.valueOf(memberId)), "查询会员");
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCode.AUTH_004);
        }
        if (brief == null || brief.getMemberId() == null) {
            throw new BizException(ErrorCode.AUTH_004);
        }
        if (brief.getStatus() == null || brief.getStatus() != 1) {
            throw new BizException("MBR_005", "您的账户已被限制，请联系客服");
        }
        redisTemplate.expire(REFRESH_KEY_PREFIX + token, REFRESH_TTL);
        return toVO(brief, token);
    }

    public void logout(MemberRefreshCmd cmd) {
        String token = trim(cmd.refreshToken());
        if (!token.isEmpty()) {
            redisTemplate.delete(REFRESH_KEY_PREFIX + token);
        }
    }

    private MemberLoginVO issueTokens(MemberBriefVO brief) {
        String refreshToken = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set(REFRESH_KEY_PREFIX + refreshToken, String.valueOf(brief.getMemberId()),
                REFRESH_TTL);
        return toVO(brief, refreshToken);
    }

    private MemberLoginVO toVO(MemberBriefVO brief, String refreshToken) {
        String nickname = brief.getNickname() == null ? "" : brief.getNickname();
        String accessToken = jwtTokenService.signMember(brief.getMemberId(), nickname);
        long expiresIn = jwtProperties.getAccessTtl() == null ? 1800L : jwtProperties.getAccessTtl().getSeconds();
        return new MemberLoginVO(accessToken, refreshToken, expiresIn, brief.getMemberId(), nickname);
    }

    private void issueNewcomerCoupons(long memberId) {
        for (Long couponId : newcomerCouponIds) {
            try {
                CouponIssueCmd issueCmd = new CouponIssueCmd();
                issueCmd.setCouponId(couponId);
                issueCmd.setMemberIds(List.of(memberId));
                issueCmd.setChannel("MP");
                ApiResult<?> result = remoteCrmService.issueCoupon(issueCmd);
                if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode())) {
                    log.warn("新人券发放失败 memberId={} couponId={} code={}", memberId, couponId,
                            result == null ? null : result.getCode());
                }
            } catch (RuntimeException e) {
                log.warn("新人券发放异常 memberId={} couponId={}", memberId, couponId, e);
            }
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static List<Long> parseIds(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        java.util.List<Long> ids = new java.util.ArrayList<>();
        for (String part : raw.split(",")) {
            String p = part.trim();
            if (!p.isEmpty()) {
                try {
                    ids.add(Long.valueOf(p));
                } catch (NumberFormatException ignored) {
                    // 忽略非法配置项
                }
            }
        }
        return List.copyOf(ids);
    }

    public static <T> T unwrap(ApiResult<T> result, String action) {
        if (result == null) {
            throw new BizException(ErrorCode.COMMON_500, action + "：下游无响应");
        }
        if (!ApiResult.SUCCESS_CODE.equals(result.getCode())) {
            throw new BizException(result.getCode(), result.getMessage() == null ? action + "失败" : result.getMessage());
        }
        return result.getData();
    }
}