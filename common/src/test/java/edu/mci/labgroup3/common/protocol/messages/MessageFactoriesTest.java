package edu.mci.labgroup3.common.protocol.messages;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * This class only tests whether the test methods of
 * ServerMessages and ClientMessages work as intended.
 * So this is a test of the test methods and not a test
 * of business logic!
 */
public class MessageFactoriesTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    @Test
    public void clientFactoryProducesDeserializableWireMessages() {
        for (Method method : ClientMessages.class.getDeclaredMethods()) {
            if (!isStringFactoryMethod(method)) {
                continue;
            }
            String json = assertDoesNotThrow(() -> (String) method.invoke(null), method.getName());
            assertDoesNotThrow(
                () -> objectMapper.readValue(json, WSClientSendable.class),
                method.getName());
        }
    }

    @Test
    public void serverFactoryProducesDeserializableWireMessages() {
        for (Method method : ServerMessages.class.getDeclaredMethods()) {
            if (!isStringFactoryMethod(method)) {
                continue;
            }
            String json = assertDoesNotThrow(() -> (String) method.invoke(null), method.getName());
            WSServerSendable message = assertDoesNotThrow(
                () -> objectMapper.readValue(json, WSServerSendable.class),
                method.getName());
            assertNotNull(message);
        }
    }

    private static boolean isStringFactoryMethod(Method method) {
        return Modifier.isStatic(method.getModifiers())
            && method.getParameterCount() == 0
            && method.getReturnType() == String.class;
    }
}
