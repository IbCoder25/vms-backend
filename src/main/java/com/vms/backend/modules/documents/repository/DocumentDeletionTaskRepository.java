
package com.vms.backend.modules.documents.repository;

import com.vms.backend.modules.documents.entity.DocumentDeletionTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface DocumentDeletionTaskRepository
        extends JpaRepository<DocumentDeletionTask, Long> {

    List<DocumentDeletionTask> findTop50ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
            Instant currentTime);
}
