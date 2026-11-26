package com.fci.employee.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fci.employee.entity.Store;
import org.apache.ibatis.annotations.Mapper;

/**
 * 门店档案 Mapper（只读依赖），固定走 fci_employee 库。
 */
@Mapper
public interface StoreMapper extends BaseMapper<Store> {

}