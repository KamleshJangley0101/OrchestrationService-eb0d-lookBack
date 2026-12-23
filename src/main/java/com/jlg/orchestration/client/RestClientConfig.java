package com.jlg.orchestration.client;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Spring configuration that provides a shared {@link RestClient.Builder} bean
 * pre-configured with default connect and read timeouts.
 */
@Configuration
public class RestClientConfig {

	/**
	 * Shared {@link RestClient.Builder} seeded with 30-second connect and read timeouts.
	 * Each component that needs a customized client should
	 * {@link RestClient.Builder#clone() clone} this builder before applying overrides.
	 *
	 * @return pre-configured {@link RestClient.Builder}
	 */
	@Bean
	public RestClient.Builder restClientBuilder() {

		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();

		factory.setConnectTimeout(30000); // 30s
		factory.setReadTimeout(30000); // 30s

		return RestClient.builder().requestFactory(factory);
	}
}
