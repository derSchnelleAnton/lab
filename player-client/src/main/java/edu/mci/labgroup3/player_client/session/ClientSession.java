package edu.mci.labgroup3.player_client.session;

import com.vaadin.flow.spring.annotation.VaadinSessionScope;
import edu.mci.labgroup3.common.protocol.messages.rest.GetActiveServersResponse;
import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;

@Component
@VaadinSessionScope
@Getter
@Setter
public class ClientSession {
    private GetActiveServersResponse selectedServer;
    private String identifierToken;
}
