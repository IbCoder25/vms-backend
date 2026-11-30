
package com.vms.backend.modules.documents.service;

import com.vms.backend.modules.documents.entity.DocumentDeletionTask;
import com.vms.backend.modules.documents.repository.DocumentDeletionTaskRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentDeletionWorkerTest {

    @Mock
    private DocumentDeletionTaskRepository taskRepository;

    @Mock
    private CloudinaryStorageService storageService;

    @InjectMocks
    private DocumentDeletionWorker deletionWorker;

    @Test
    void processDeletionTasksShouldDeleteSuccessfulTask() {

        DocumentDeletionTask task = new DocumentDeletionTask();
        ReflectionTestUtils.setField(task, "id", 1L);
        task.setPublicId("vms/document-1");
        task.setResourceType("raw");
        task.setAttempts(0);

        when(taskRepository
                .findTop50ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
                        any(Instant.class)))
                .thenReturn(List.of(task));

        deletionWorker.processDeletionTasks();

        verify(storageService).deleteFile("vms/document-1", "raw");
        verify(taskRepository).deleteById(1L);
        verify(taskRepository, never()).save(any());
    }

    @Test
    void processDeletionTasksShouldScheduleRetryWhenCloudinaryFails() {

        DocumentDeletionTask task = new DocumentDeletionTask();
        ReflectionTestUtils.setField(task, "id", 2L);
        task.setPublicId("vms/document-2");
        task.setResourceType("raw");
        task.setAttempts(0);

        when(taskRepository
                .findTop50ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
                        any(Instant.class)))
                .thenReturn(List.of(task));

        doThrow(new RuntimeException("Cloudinary unavailable"))
                .when(storageService)
                .deleteFile("vms/document-2", "raw");

        Instant beforeProcessing = Instant.now();

        deletionWorker.processDeletionTasks();

        verify(taskRepository).save(task);
        verify(taskRepository, never()).deleteById(anyLong());

        assertEquals(1, task.getAttempts());
        assertEquals("Cloudinary unavailable", task.getLastError());

        assertNotNull(task.getNextAttemptAt());
        assertTrue(task.getNextAttemptAt().isAfter(beforeProcessing));
    }

    @Test
    void processDeletionTasksShouldIncreaseRetryDelay() {

        DocumentDeletionTask task = new DocumentDeletionTask();
        ReflectionTestUtils.setField(task, "id", 3L);
        task.setPublicId("vms/document-3");
        task.setResourceType("raw");
        task.setAttempts(2);

        when(taskRepository
                .findTop50ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
                        any(Instant.class)))
                .thenReturn(List.of(task));

        doThrow(new RuntimeException("Temporary failure"))
                .when(storageService)
                .deleteFile("vms/document-3", "raw");

        Instant beforeProcessing = Instant.now();

        deletionWorker.processDeletionTasks();

        assertEquals(3, task.getAttempts());

        long delay = task.getNextAttemptAt().getEpochSecond()
                - beforeProcessing.getEpochSecond();

        assertTrue(delay >= 120 && delay <= 121);
        verify(taskRepository).save(task);
    }

    @Test
    void processDeletionTasksShouldDoNothingWhenQueueIsEmpty() {

        when(taskRepository
                .findTop50ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
                        any(Instant.class)))
                .thenReturn(List.of());

        deletionWorker.processDeletionTasks();

        verifyNoInteractions(storageService);
        verify(taskRepository, never()).deleteById(anyLong());
        verify(taskRepository, never()).save(any());
    }
}
