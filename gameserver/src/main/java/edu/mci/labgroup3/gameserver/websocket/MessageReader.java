package edu.mci.labgroup3.gameserver.websocket;

import java.util.Arrays;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.EmptyData;

/**
 * Turns received JSON into client messages.
 *
 * <p>Implements RA-04, SA-08 and KA-02.
 */
@Component
@RequiredArgsConstructor
public class MessageReader {

    private static final String UNREADABLE = "The message is not a valid message envelope.";
    private static final String INVALID = "Unknown message type or invalid data.";

    private final ObjectMapper objectMapper;

    /**
     * Reads one client message.
     *
     * @param json received text
     * @return the message
     * @throws InvalidMessageException if the text does not match the interface contract
     */
    public WSClientSendable read(String json) {
        JsonNode envelope = readEnvelope(json);
        JsonNode type = envelope.path("type");
        if (!type.isString()) {
            throw new InvalidMessageException(UNREADABLE, null);
        }
        String messageType = type.asString();
        JsonNode data = envelope.path("data");
        if (!data.isObject()) {
            throw new InvalidMessageException(INVALID, messageType);
        }

        WSClientSendable message = readMessage(envelope, messageType);
        if (requiresEmptyData(message) && !data.isEmpty()) {
            throw new InvalidMessageException(INVALID, messageType);
        }
        return message;
    }

    private JsonNode readEnvelope(String json) {
        try {
            return objectMapper.reader()
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readTree(json);
        } catch (JacksonException exception) {
            throw new InvalidMessageException(UNREADABLE, null, exception);
        }
    }

    private WSClientSendable readMessage(JsonNode envelope, String messageType) {
        try {
            // Additional fields are ignored, so that clients of other groups stay compatible.
            return objectMapper.readerFor(WSClientSendable.class)
                    .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .readValue(envelope);
        } catch (JacksonException exception) {
            throw new InvalidMessageException(INVALID, messageType, exception);
        }
    }

    /** The contract forbids additional fields only where it defines the data as {@code EmptyData}. */
    private boolean requiresEmptyData(WSClientSendable message) {
        return Arrays.stream(message.getClass().getDeclaredFields())
                .anyMatch(field -> field.getType() == EmptyData.class);
    }
}
