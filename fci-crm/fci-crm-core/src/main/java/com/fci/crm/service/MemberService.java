package com.fci.crm.service;

import com.fci.common.api.PageResult;
import com.fci.crm.dto.MemberDtos.MemberAssetVO;
import com.fci.crm.dto.MemberDtos.MemberLevelVO;
import com.fci.crm.dto.MemberDtos.MemberQuery;
import com.fci.crm.dto.MemberDtos.MemberRegisterCmd;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.crm.dto.MemberDtos.MemberUpdateCmd;
import com.fci.crm.dto.MemberDtos.MemberVO;
import com.fci.crm.dto.MemberDtos.PointsChangeCmd;
import com.fci.crm.dto.MemberDtos.PointsRecordVO;

import java.util.List;

/**
 * 会员档案与积分服务（REQ-MEMBER-001～007）。
 */
public interface MemberService {

	MemberVO register(MemberRegisterCmd cmd);

	MemberVO getMember(Long memberId);

	MemberVO getByPhone(String phone);

	PageResult<MemberVO> pageMembers(MemberQuery query);

	MemberVO updateMember(Long memberId, MemberUpdateCmd cmd);

	void cancelMember(Long memberId);

	PointsRecordVO changePoints(Long memberId, PointsChangeCmd cmd);

	PageResult<PointsRecordVO> pagePoints(Long memberId, long current, long size);

	MemberSnapshotVO snapshot(Long memberId);

	MemberLevelVO getMemberLevel(Long memberId);

	MemberAssetVO getAsset(Long memberId);

	List<MemberLevelVO> listLevels();

	/**
	 * 顾客端注册（验证码已由 fci-auth 校验）：已存在手机号抛 MBR_002。
	 */
	com.fci.crm.dto.MallDtos.MemberBriefVO registerMall(MemberRegisterCmd cmd);

	/**
	 * 会员简报（不存在返回 null）。
	 */
	com.fci.crm.dto.MallDtos.MemberBriefVO brief(Long memberId);

	/**
	 * 按手机号取会员简报（不存在返回 null）。
	 */
	com.fci.crm.dto.MallDtos.MemberBriefVO briefByPhone(String phone);

	/**
	 * 按手机号取会员简报（不存在抛 MBR_001）。
	 */
	com.fci.crm.dto.MallDtos.MemberBriefVO requireBriefByPhone(String phone);

}
