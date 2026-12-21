package com.fci.crm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fci.crm.entity.MemberBalance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

@Mapper
public interface MemberBalanceMapper extends BaseMapper<MemberBalance> {

	/**
	 * 乐观锁 CAS 增减余额：仅当 version 匹配时更新，成功返回 1，冲突返回 0。
	 * @param balanceDelta  余额变动量（正增负减）
	 * @param rechargeDelta 累计充值变动量
	 */
	@Update("UPDATE crm_member_balance SET balance = balance + #{balanceDelta}, "
			+ "total_recharge = total_recharge + #{rechargeDelta}, version = version + 1, update_time = NOW() "
			+ "WHERE id = #{id} AND version = #{version} AND is_deleted = 0")
	int applyDelta(@Param("id") Long id, @Param("version") Integer version,
			@Param("balanceDelta") BigDecimal balanceDelta, @Param("rechargeDelta") BigDecimal rechargeDelta);

}