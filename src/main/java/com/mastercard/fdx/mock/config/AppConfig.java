package com.mastercard.fdx.mock.config;

import com.mastercard.fdx.mock.interceptor.AuthorizationInterceptor;
import com.mastercard.fdx.mock.interceptor.FdxApiInteractionIdInterceptor;
import com.mastercard.fdx.mock.interceptor.RequestInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AppConfig implements  WebMvcConfigurer{

	@Autowired
	private RequestInterceptor requestInterceptor;

	@Autowired
	private AuthorizationInterceptor cdrAuthorizationInterceptor;

	@Autowired
	private FdxApiInteractionIdInterceptor fdxApiInteractionIdInterceptor;

	/**
	 * Added 3 interceptors to registry
	 * 1) fdxApiInteractionIdInterceptor, validates the mandatory x-fapi-interaction-id UUID on /fdx/v6/** paths.
	 * 2) requestInterceptor, for service-to-service communication that doesn't require OAuth tokens.
	 * 3) cdrAuthorizationInterceptor, for client-to-server communication that requires OAuth tokens.
	 * @param registry
	 */
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(fdxApiInteractionIdInterceptor).addPathPatterns("/fdx/v6/**");
		registry.addInterceptor(requestInterceptor);
		registry.addInterceptor(cdrAuthorizationInterceptor);
	}

}
