package com.fci.employee.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fci.employee.entity.OperationLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作审计 Mapper，固定走 fci_employee 库。
 */
@Mapper
public interface OperationLogMapper extends BaseMapper<OperationLog> {

}