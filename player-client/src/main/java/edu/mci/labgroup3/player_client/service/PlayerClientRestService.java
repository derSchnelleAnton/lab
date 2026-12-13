package edu.mci.labgroup3.player_client.service;

import java.util.List;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;


import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;
import edu.mci.labgroup3.common.model.GameState;
import edu.mci.labgroup3.common.protocol.messages.rest.ErrorResponse;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;

@RequiredArgsConstructor
@Service
public class PlayerClientRestService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public List<GetActiveServersResponse> getActiveServers() {
        return getActiveServers(null);
    }

    public List<GetActiveServersResponse> getActiveServers(GameState status) {
        return withErrorHandling(
            restClient.get()
                .uri(uriBuilder -> {
                    UriBuilder builder = uriBuilder.path("/api/servers");
                    if (status != null) {
                        builder.queryParam("status", status.getCode());
                    }
                    return builder.build();
                })
                .retrieve()
        ).body(new ParameterizedTypeReference<List<GetActiveServersResponse>>() {});
    }

    private RestClient.ResponseSpec withErrorHandling(RestClient.ResponseSpec spec) {
        return spec.onStatus(HttpStatusCode::isError, (request, response) -> {
            ErrorResponse error = objectMapper.readValue(response.getBody(), ErrorResponse.class);
            throw new DirectoryServerException(response.getStatusCode(), error.error());
        });
    }
}
