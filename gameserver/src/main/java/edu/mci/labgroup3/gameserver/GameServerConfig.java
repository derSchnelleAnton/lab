package edu.mci.labgroup3.gameserver;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/**
 * Provides the configuration properties, the clock and the timer of the game server.
 *
 * <p>Implements SCH-C-01.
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
}
