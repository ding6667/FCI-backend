package com.fci.employee.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fci.employee.entity.ApprovalRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 审批留痕 Mapper，固定走 fci_employee 库。
 */
@Mapper
public interface ApprovalRecordMapper extends BaseMapper<ApprovalRecord> {

}