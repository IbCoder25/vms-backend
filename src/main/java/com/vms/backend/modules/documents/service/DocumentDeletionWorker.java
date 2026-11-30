
package com.vms.backend.modules.documents.service;

import com.vms.backend.modules.documents.entity.DocumentDeletionTask;
import com.vms.backend.modules.documents.repository.DocumentDeletionTaskRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class DocumentDeletionWorker {

    private static final Logger log = LoggerFactory.getLogger(DocumentDeletionWorker.class);

    private static final int MAX_BACKOFF_SECONDS = 3600;

    private final DocumentDeletionTaskRepository taskRepository;
    private final CloudinaryStorageService storageService;

    public DocumentDeletionWorker(
            DocumentDeletionTaskRepository taskRepository,
            CloudinaryStorageService storageService) {
        this.taskRepository = taskRepository;
        this.storageService = storageService;
    }

    @Scheduled(fixedDelay = 30000)
    public void processDeletionTasks() {

        List<DocumentDeletionTask> tasks = taskRepository
                .findTop50ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
                        Instant.now());

        for (DocumentDeletionTask task : tasks) {
            processTask(task);
        }
    }

    private void processTask(DocumentDeletionTask task) {

        try {
            storageService.deleteFile(
                    task.getPublicId(),
                    task.getResourceType());

            taskRepository.deleteById(task.getId());

            log.info(
                    "Document deletion task {} completed.",
                    task.getId());

        } catch (RuntimeException exception) {

            int attempts = task.getAttempts() + 1;
            task.setAttempts(attempts);

            long delay = Math.min(
                    30L * (1L << Math.min(attempts - 1, 7)),
                    MAX_BACKOFF_SECONDS);

            task.setNextAttemptAt(
                    Instant.now().plusSeconds(delay));

            String errorMessage = exception.getMessage();

            if (errorMessage == null || errorMessage.isBlank()) {
                errorMessage = "Unknown storage deletion error.";
            }

            if (errorMessage.length() > 1000) {
                errorMessage = errorMessage.substring(0, 1000);
            }

            task.setLastError(errorMessage);

            taskRepository.save(task);

            log.warn(
                    "Document deletion task {} failed. Retry scheduled in {} seconds.",
                    task.getId(),
                    delay);
        }
    }
}
