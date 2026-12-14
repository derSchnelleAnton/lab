package edu.mci.labgroup3.gameserver.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import edu.mci.labgroup3.common.model.GameState;
import edu.mci.labgroup3.common.protocol.messages.rest.Heartbeat;
import edu.mci.labgroup3.common.protocol.messages.rest.HeartbeatResponse;
import edu.mci.labgroup3.common.protocol.messages.rest.RegisterServerRequest;
import edu.mci.labgroup3.common.protocol.messages.rest.RegisterServerResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Basic tests for GameServerRestService against a mocked directory server.
 */
class GameServerRestServiceTests {

    private static final String BASE_URL = "http://localhost:8080";
    private static final String API_KEY = "test-key";

    private MockRestServiceServer server;
    private GameServerRestService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
            .baseUrl(BASE_URL)
            .defaultHeader("X-API-Key", API_KEY);
        server = MockRestServiceServer.bindTo(builder).build();
        ObjectMapper objectMapper = JsonMapper.builder().build();
        service = new GameServerRestService(builder.build(), objectMapper);
    }

    @Test
    void registerServer_sendsRegistrationAndParsesResponse() {
        server.expect(requestTo(BASE_URL + "/api/servers"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("X-API-Key", API_KEY))
            .andExpect(content().json(
                "{\"name\":\"MCI Arena #1\",\"host\":\"192.168.1.100\",\"port\":9000,\"maxPlayers\":4}"))
            .andRespond(withStatus(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                    {"serverId":"srv-1","heartbeatIntervalSeconds":10}
                    """));

        RegisterServerResponse response = service.registerServer(
            new RegisterServerRequest("MCI Arena #1", "192.168.1.100", 9000, 4));

        assertThat(response.serverId()).isEqualTo("srv-1");
        assertThat(response.heartbeatIntervalSeconds()).isEqualTo(10);
        server.verify();
    }

    @Test
    void sendHeartbeat_updatesServerState() {
        server.expect(requestTo(BASE_URL + "/api/servers/srv-1/heartbeat"))
            .andExpect(method(HttpMethod.PUT))
            .andExpect(header("X-API-Key", API_KEY))
            .andExpect(content().json(
                "{\"status\":\"RUNNING\",\"currentPlayers\":3,\"maxPlayers\":4}"))
            .andRespond(withSuccess("{\"acknowledged\":true}", MediaType.APPLICATION_JSON));

        HeartbeatResponse response = service.sendHeartbeat("srv-1",
            new Heartbeat(GameState.RUNNING, 3, 4));

        assertThat(response.acknowledged()).isTrue();
        server.verify();
    }

    @Test
    void unregisterServer_deletesById() {
        server.expect(requestTo(BASE_URL + "/api/servers/srv-1"))
            .andExpect(method(HttpMethod.DELETE))
            .andRespond(withNoContent());

        service.unregisterServer("srv-1");

        server.verify();
    }

    @Test
    void registerServer_translatesErrorBodyIntoException() {
        server.expect(requestTo(BASE_URL + "/api/servers"))
            .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"INVALID_API_KEY\"}"));

        assertThatThrownBy(() -> service.registerServer(
            new RegisterServerRequest("MCI Arena #1", "192.168.1.100", 9000, 4)))
            .isInstanceOf(DirectoryServerException.class)
            .hasMessageContaining("INVALID_API_KEY");
    }
}
