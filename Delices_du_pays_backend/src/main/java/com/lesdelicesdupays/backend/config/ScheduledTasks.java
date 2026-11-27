package com.lesdelicesdupays.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;

/**
 * Tâches de ménage exécutées automatiquement.
 */
@Component
public class ScheduledTasks {

    private static final Logger log = LoggerFactory.getLogger(ScheduledTasks.class);

    private final ClientSessionService clientSessionService;

    public ScheduledTasks(ClientSessionService clientSessionService) {
        this.clientSessionService = clientSessionService;
    }

    // Toutes les minutes (60 000 ms), 1 minute après la fin de l'exécution précédente
    @Scheduled(fixedDelayString = "${app.session.cleanup-interval-ms:60000}")
    public void closeInactiveSessions() {
        int closed = clientSessionService.closeInactiveSessions();
        if (closed > 0) {
            log.info("{} session(s) client fermée(s) pour inactivité", closed);
        }
    }
}