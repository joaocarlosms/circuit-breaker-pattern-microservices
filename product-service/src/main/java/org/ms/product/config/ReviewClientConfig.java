package org.ms.product.config;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class ReviewClientConfig {

    @Bean
    RestClient reviewRestClient(RestClient.Builder builder,
            @Value("${review-service.base-url}") String baseUrl,
            @Value("${review-service.connect-timeout}") Duration connectTimeout,
            @Value("${review-service.read-timeout}") Duration readTimeout) {
        var requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(connectTimeout).build());
        requestFactory.setReadTimeout(readTimeout);
        return builder.baseUrl(baseUrl).requestFactory(requestFactory).build();
    }
}
