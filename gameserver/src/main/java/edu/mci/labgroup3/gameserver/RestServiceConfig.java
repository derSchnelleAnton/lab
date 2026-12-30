package edu.mci.labgroup3.gameserver;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;


@Configuration
public class RestServiceConfig {

    @Bean
    public RestClient restClient(
            //@Value("${directory-server.base-url:http://localhost:8080}") String baseUrl,
            @Value("https://labgroupthree-bjfcfkfzfyazh2f2.westus3-01.azurewebsites.net") String baseUrl,
            @Value("${directory-server.api-key}") String apiKey) {
        return RestClient.builder()
            .baseUrl(baseUrl)
            .defaultHeader("X-API-Key", apiKey)
            .build();
    }
}