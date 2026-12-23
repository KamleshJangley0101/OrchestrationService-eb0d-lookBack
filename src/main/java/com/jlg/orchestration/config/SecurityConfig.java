package com.jlg.orchestration.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Enforces HTTP Basic Auth on all API endpoints.
 * Credentials are supplied via {@code OLE_INBOUND_USERNAME} / {@code OLE_INBOUND_PASSWORD}
 * environment variables, bound through {@code spring.security.user.*}.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Value("${security.inbound.enabled:true}")
	private boolean inboundSecurityEnabled;

	private final SecurityErrorHandler securityErrorHandler;

	public SecurityConfig(SecurityErrorHandler securityErrorHandler) {
		this.securityErrorHandler = securityErrorHandler;
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.exceptionHandling(ex -> ex
				.authenticationEntryPoint(securityErrorHandler)
				.accessDeniedHandler(securityErrorHandler))
			// REST API — no browser sessions or CSRF tokens needed
			.csrf(csrf -> csrf.disable())
			.sessionManagement(session -> session
				.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> {
				if (!inboundSecurityEnabled) {
					auth.anyRequest().permitAll();
				} else {
					// Prometheus scraping must be reachable without credentials
					auth.requestMatchers("/actuator/prometheus", "/actuator/health").permitAll()
						// Swagger UI accessible without auth for developer convenience
						.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/api-docs/**").permitAll()
						// Kubernetes liveness/readiness probe — no credentials available to kube-probe
						.requestMatchers("/api/status").permitAll()
					  // Error dispatch must be reachable, otherwise real 400/405 errors are masked as 401
					  .requestMatchers("/error").permitAll()
						// All other requests (including /v1/orders/**) require authentication
						.anyRequest().authenticated();
				}
			});

		if (inboundSecurityEnabled) {
			http.httpBasic(basic -> basic.authenticationEntryPoint(securityErrorHandler));
		} else {
			http.httpBasic(basic -> basic.disable());
		}

		return http.build();
	}
}
