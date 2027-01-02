package edu.mci.labgroup3.gameserver;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import edu.mci.labgroup3.common.domain.GameConfig;
import edu.mci.labgroup3.gameserver.lobby.IdentifierTokenGenerator;
import edu.mci.labgroup3.gameserver.lobby.Lobby;
import edu.mci.labgroup3.gameserver.lobby.UsernameValidator;

/**
 * Provides the configuration properties, the clock, the timer and the lobby of the game server.
 *
 * <p>Implements SCH-C-01 and FA-24.
 */
@Configuration
@EnableConfigurationProperties(GameServerProperties.class)
public class GameServerConfig {

    /**
     * Provides the clock for all timestamps of the game server.
     *
     * @return clock in UTC
     */
    @Bean
    public Clock gameServerClock() {
        return Clock.systemUTC();
    }

    /**
     * Provides the scheduler that ends login windows.
     *
     * @return scheduler with a single thread
     */
    @Bean
    public TaskScheduler loginWindowScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setThreadNamePrefix("login-window-");
        // Most windows are cancelled by a login or disconnect and must not stay in the queue.
        scheduler.setRemoveOnCancelPolicy(true);
        return scheduler;
    }

    /**
     * Provides the lobby, set up with the default configuration.
     *
     * @param usernameValidator check for the names of new members
     * @param tokenGenerator source of the tokens of new members
     * @return empty lobby
     */
    @Bean
    public Lobby lobby(UsernameValidator usernameValidator, IdentifierTokenGenerator tokenGenerator) {
        return new Lobby(GameConfig.withDefaults(), usernameValidator, tokenGenerator);
    }
}
