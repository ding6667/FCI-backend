package com.fci.oms.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 当前操作者上下文工具。
 *
 * @author fci
 */
public final class OperatorContext {

	private OperatorContext() {
	}

	public static OperatorUser current() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof OperatorUser user) {
			return user;
		}
		return null;
	}

	public static Long currentEmpId() {
		OperatorUser user = current();
		return user == null ? null : user.empId();
	}

	public static String currentEmpName() {
		OperatorUser user = current();
		return user == null ? null : user.empName();
	}

	public static Long currentStoreId() {
		OperatorUser user = current();
		return user == null ? null : user.storeId();
	}

}
