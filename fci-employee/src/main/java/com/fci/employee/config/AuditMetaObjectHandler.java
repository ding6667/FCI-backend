package com.fci.employee.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;

/**
 * 员工域审计字段填充。
 *
 * <p>
 * 只负责 createTime / updateTime；t_operation_log 是流水表，实体没有 updateTime 字段，
 * hasSetter 判断使其在 insert 时只填 createTime。
 * </p>
 */
public class AuditMetaObjectHandler implements MetaObjectHandler {

	@Override
	public void insertFill(MetaObject metaObject) {
		LocalDateTime now = LocalDateTime.now();
		setIfPresent(metaObject, "createTime", now);
		setIfPresent(metaObject, "updateTime", now);
		// 逻辑删除列 NOT NULL DEFAULT 0，MyBatis-Plus 默认 INSERT 策略会把显式 null 写入，这里统一补 0
		if (metaObject.hasSetter("isDeleted") && metaObject.getValue("isDeleted") == null) {
			metaObject.setValue("isDeleted", 0);
		}
	}

	@Override
	public void updateFill(MetaObject metaObject) {
		setIfPresent(metaObject, "updateTime", LocalDateTime.now());
	}

	private static void setIfPresent(MetaObject metaObject, String fieldName, LocalDateTime value) {
		if (metaObject.hasSetter(fieldName)) {
			metaObject.setValue(fieldName, value);
		}
	}

}