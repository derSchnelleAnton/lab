package edu.mci.labgroup3.player_client;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestServiceConfig {

    @Bean
    public RestClient restClient() {
        return RestClient.builder()
            //.baseUrl("http://localhost:8080")
            .baseUrl("https://labgroupthree-bjfcfkfzfyazh2f2.westus3-01.azurewebsites.net")
            .build();
    }
}