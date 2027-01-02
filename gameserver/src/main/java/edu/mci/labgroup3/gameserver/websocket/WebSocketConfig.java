package edu.mci.labgroup3.gameserver.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Publishes the WebSocket endpoint {@code /game}.
 *
 * <p>Implements KA-01, KA-02 and SA-08.
 */
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final GameWebSocketHandler gameWebSocketHandler;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Clients of other groups are served from their own origins.
        registry.addHandler(gameWebSocketHandler, "/game").setAllowedOrigins("*");
    }
}
