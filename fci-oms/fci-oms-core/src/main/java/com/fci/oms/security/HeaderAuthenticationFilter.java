package com.fci.oms.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * 网关注入的操作者信息转认证上下文（X-User-Id/X-User-Name/X-Store-Id/X-Perms）。
 *
 * <p>
 * 内部服务调用（/inner/**）由 fci-security 的 InnerAuthFilter 前置校验签名，本过滤器不再校验。
 * </p>
 *
 * @author fci
 */
@Component
public class HeaderAuthenticationFilter extends OncePerRequestFilter {

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String userId = request.getHeader("X-User-Id");
		String userName = request.getHeader("X-User-Name");
		String storeId = request.getHeader("X-Store-Id");
		String perms = request.getHeader("X-Perms");
		if (StringUtils.hasText(userId)) {
			List<SimpleGrantedAuthority> authorities = StringUtils.hasText(perms)
					? Arrays.stream(perms.split(",")).filter(StringUtils::hasText)
						.map(p -> new SimpleGrantedAuthority("ROLE_" + p)).toList()
					: List.of();
			OperatorUser user = new OperatorUser(
					Long.parseLong(userId),
					StringUtils.hasText(userName) ? userName : "",
					StringUtils.hasText(storeId) ? Long.parseLong(storeId) : null,
					authorities.stream().map(SimpleGrantedAuthority::getAuthority).toList());
			UsernamePasswordAuthenticationToken authentication =
					new UsernamePasswordAuthenticationToken(user, null, authorities);
			SecurityContextHolder.getContext().setAuthentication(authentication);
		}
		filterChain.doFilter(request, response);
	}

}
