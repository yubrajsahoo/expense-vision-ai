package io.github.yubrajsahoo.vision.expensecoreapi.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

/**
 * Configures the dedicated {@link RestClient} used to call {@code expense-vision-service}.
 *
 * @author Yubraj Sahoo
 * @since 2026-12-27
 */
@Configuration
@EnableConfigurationProperties(VisionServiceProperties.class)
public class VisionClientConfig {

    /**
     * Creates a {@link RestClient} configured with base URL and explicit connect/read timeouts.
     *
     * @param properties vision service connection properties
     * @return configured {@link RestClient} instance
     */
    @Bean
    public RestClient visionRestClient(VisionServiceProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());

        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }
}
