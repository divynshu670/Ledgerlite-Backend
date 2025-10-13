//outbox/OutboxPublisher
package com.ledgerlite.transaction_service.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class OutboxPublisher {
    private final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final OutboxRepository repo;
    private final OutboxSender sender;
    private final int batchSize = 10;

    public OutboxPublisher(OutboxRepository repo, OutboxSender sender) {
        this.repo = repo;
        this.sender = sender;
    }

    @Scheduled(fixedDelayString = "${outbox.poll.ms:5000}")
    public void pollAndPublish() {
        try {
            publishBatch();
        } catch (Exception e) {
            log.error("Outbox publisher failure: {}", e.getMessage(), e);
        }
    }

    @Transactional
    public void publishBatch() {
        List<OutboxMessage> batch = repo.fetchUnpublishedBatch(batchSize);
        if (batch == null || batch.isEmpty()) {
            return;
        }
        for (OutboxMessage m : batch) {
            boolean ok = false;
            try {
                ok = sender.send(m);
            } catch (Exception e) {
                log.error("Sender exception for outbox id={}: {}", m.getId(), e.getMessage());
            }
            if (ok) {
                repo.markPublished(m.getId());
                log.info("Marked outbox id {} published", m.getId());
            } else {
                log.warn("Failed to send outbox id {}, will retry later", m.getId());
            }
        }
    }
}
