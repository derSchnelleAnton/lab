package edu.mci.labgroup3.gameserver.websocket;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.cfg.EnumFeature;
import tools.jackson.databind.type.LogicalType;

import edu.mci.labgroup3.common.protocol.messages.WSClientSendable;
import edu.mci.labgroup3.common.protocol.messages.shared_components.EmptyData;

/**
 * Turns received JSON into client messages.
 *
 * <p>Implements RA-04, SA-08 and KA-02.
 */
@Component
public class MessageReader {

    private static final String UNREADABLE = "The message is not a valid message envelope.";
    private static final String INVALID = "Unknown message type or invalid data.";

    private final ObjectMapper strictMapper;

    /**
     * Creates a reader that does not convert values of a wrong JSON type.
     *
     * @param objectMapper application mapper, which stays unchanged
     */
    public MessageReader(ObjectMapper objectMapper) {
        this.strictMapper = objectMapper.rebuild()
                .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
                .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                .enable(EnumFeature.FAIL_ON_NUMBERS_FOR_ENUMS)
                // Turning numbers and booleans into text is not covered by the switches above.
                .withCoercionConfig(LogicalType.Textual, config -> config
                        .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                        .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                        .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail))
                .build();
    }

    /**
     * Reads one client message.
     *
     * @param json received text
     * @return the message
     * @throws InvalidMessageException if the text does not match the interface contract
     */
    public WSClientSendable read(String json) {
        JsonNode envelope = readEnvelope(json);
        // Checked first, so that no such text is echoed as the type of an ERROR.
        if (!hasOnlySendableText(envelope)) {
            throw new InvalidMessageException(UNREADABLE, null);
        }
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
            return strictMapper.reader()
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readTree(json);
        } catch (JacksonException exception) {
            throw new InvalidMessageException(UNREADABLE, null, exception);
        }
    }

    private WSClientSendable readMessage(JsonNode envelope, String messageType) {
        try {
            // Additional fields are ignored, so that clients of other groups stay compatible.
            return strictMapper.readerFor(WSClientSendable.class)
                    .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .readValue(envelope);
        } catch (JacksonException exception) {
            throw new InvalidMessageException(INVALID, messageType, exception);
        }
    }

    /**
     * An unpaired surrogate cannot be written as UTF-8, so sending it on would break the connection of the receiver.
     * The recursion is bounded by the nesting limit of the parser.
     */
    private boolean hasOnlySendableText(JsonNode node) {
        if (node.isString()) {
            return isEncodable(node.asString());
        }
        boolean hasSendableNames = node.propertyNames().stream().allMatch(this::isEncodable);
        return hasSendableNames && node.valueStream().allMatch(this::hasOnlySendableText);
    }

    private boolean isEncodable(String text) {
        return StandardCharsets.UTF_8.newEncoder().canEncode(text);
    }

    /** The contract forbids additional fields only where it defines the data as {@code EmptyData}. */
    private boolean requiresEmptyData(WSClientSendable message) {
        return Arrays.stream(message.getClass().getDeclaredFields())
                .anyMatch(field -> field.getType() == EmptyData.class);
    }
}
