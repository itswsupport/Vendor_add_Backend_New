package com.repl.vendor.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.UrlHandlerFilter;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.repl.vendor.security.AuthInterceptor;
import com.repl.vendor.security.CurrentUserResolver;

/**
 * Login-token check on every endpoint (AuthInterceptor), the AuthUser controller parameter
 * (CurrentUserResolver), and CORS for callers that reach the API directly. The Next.js app goes
 * through its own /vas/api proxy and does not need CORS.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final AppProperties props;
	private final AuthInterceptor authInterceptor;
	private final CurrentUserResolver currentUserResolver;

	public WebConfig(AppProperties props, AuthInterceptor authInterceptor, CurrentUserResolver currentUserResolver) {
		this.props = props;
		this.authInterceptor = authInterceptor;
		this.currentUserResolver = currentUserResolver;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		// /error is Spring's own error page: it must answer even when the token check failed.
		registry.addInterceptor(authInterceptor).addPathPatterns("/**").excludePathPatterns("/error");
	}

	@Override
	public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
		resolvers.add(currentUserResolver);
	}

	/**
	 * The frontend (Next.js, trailingSlash: true) calls "/auth/login/" with a trailing slash,
	 * which Spring no longer matches by default. This filter treats "/x/" as "/x".
	 */
	@Bean
	public UrlHandlerFilter trailingSlashFilter() {
		return UrlHandlerFilter.trailingSlashHandler("/**").wrapRequest().build();
	}

	@Override
	public void addCorsMappings(CorsRegistry registry) {
		registry.addMapping("/**")
				.allowedOriginPatterns(props.cors().allowedOrigins().toArray(String[]::new))
				.allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
				.allowedHeaders("*")
				// Lets a browser calling the API directly read the renewed session token.
				.exposedHeaders(AuthInterceptor.RENEWED_TOKEN_HEADER);
	}
}
