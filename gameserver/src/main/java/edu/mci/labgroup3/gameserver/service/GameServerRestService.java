package edu.mci.labgroup3.gameserver.service;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;


import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;
import edu.mci.labgroup3.common.protocol.messages.rest.ErrorResponse;
import edu.mci.labgroup3.common.protocol.messages.rest.Heartbeat;
import edu.mci.labgroup3.common.protocol.messages.rest.HeartbeatResponse;
import edu.mci.labgroup3.common.protocol.messages.rest.RegisterServerRequest;
import edu.mci.labgroup3.common.protocol.messages.rest.RegisterServerResponse;

@RequiredArgsConstructor
@Service
public class GameServerRestService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public RegisterServerResponse registerServer(RegisterServerRequest request) {
        return withErrorHandling(
            restClient.post()
                .uri("/api/servers")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
        ).body(RegisterServerResponse.class);
    }

    public HeartbeatResponse sendHeartbeat(String serverId, Heartbeat heartbeat) {
        return withErrorHandling(
            restClient.put()
                .uri("/api/servers/{id}/heartbeat", serverId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(heartbeat)
                .retrieve()
        ).body(HeartbeatResponse.class);
    }

    public void unregisterServer(String serverId) {
        withErrorHandling(
            restClient.delete()
                .uri("/api/servers/{id}", serverId)
                .retrieve()
        ).toBodilessEntity();
    }

    private RestClient.ResponseSpec withErrorHandling(RestClient.ResponseSpec spec) {
        return spec.onStatus(HttpStatusCode::isError, (request, response) -> {
            ErrorResponse error = objectMapper.readValue(response.getBody(), ErrorResponse.class);
            throw new DirectoryServerException(response.getStatusCode(), error.error());
        });
    }
}
