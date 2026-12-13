package edu.mci.labgroup3.player_client.service;

import java.util.List;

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
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Basic tests for PlayerClientRestService against a mocked directory server.
 */
class PlayerClientRestServiceTests {

    private static final String BASE_URL = "http://localhost:8080";

    private MockRestServiceServer server;
    private PlayerClientRestService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        ObjectMapper objectMapper = JsonMapper.builder().build();
        service = new PlayerClientRestService(builder.build(), objectMapper);
    }

    @Test
    void getActiveServers_parsesServerList() {
        server.expect(requestTo(BASE_URL + "/api/servers"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("""
                [
                  {
                    "serverId": "srv-1",
                    "name": "MCI Arena #1",
                    "host": "192.168.1.100",
                    "port": 9000,
                    "maxPlayers": 4,
                    "currentPlayers": 2,
                    "status": "LOBBY"
                  }
                ]
                """, MediaType.APPLICATION_JSON));

        List<GetActiveServersResponse> servers = service.getActiveServers();

        assertThat(servers).hasSize(1);
        GetActiveServersResponse first = servers.get(0);
        assertThat(first.serverId()).isEqualTo("srv-1");
        assertThat(first.name()).isEqualTo("MCI Arena #1");
        assertThat(first.port()).isEqualTo(9000L);
        assertThat(first.currentPlayers()).isEqualTo(2);
        assertThat(first.status()).isEqualTo(GameState.LOBBY);
        server.verify();
    }

    @Test
    void getActiveServers_sendsStatusFilter() {
        server.expect(requestTo(BASE_URL + "/api/servers?status=LOBBY"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        List<GetActiveServersResponse> servers = service.getActiveServers(GameState.LOBBY);

        assertThat(servers).isEmpty();
        server.verify();
    }

    @Test
    void getActiveServers_translatesErrorBodyIntoException() {
        server.expect(requestTo(BASE_URL + "/api/servers"))
            .andRespond(withStatus(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"SERVER_NOT_FOUND\"}"));

        assertThatThrownBy(() -> service.getActiveServers())
            .isInstanceOf(DirectoryServerException.class)
            .hasMessageContaining("SERVER_NOT_FOUND");
    }
}
