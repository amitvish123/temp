// repository/SequenceResetRepository.java
package com.examcontest.qpc.repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class SequenceResetRepository {

    private final EntityManager em;

    public void resetAllSequences() {
        resetSequence("contests_id_seq",                 "contests");
        resetSequence("contest_files_id_seq",            "contest_files");
        resetSequence("master_questions_id_seq",         "master_questions");
        resetSequence("subjects_id_seq",                 "subjects");
        resetSequence("exam_data_id_seq",                "exam_data");
        resetSequence("question_expert_mapping_id_seq",  "question_expert_mapping");
        resetSequence("question_approver_mapping_id_seq","question_approver_mapping");
    }

    private void resetSequence(String sequenceName, String tableName) {
        try {
            // setval to MAX(id) so next generated id starts above all imported ids
            em.createNativeQuery(
                    "SELECT setval('" + sequenceName + "', " +
                            "COALESCE((SELECT MAX(id) FROM " + tableName + "), 1))"
            ).getSingleResult();

            log.info("Sequence reset: {} → MAX(id) of {}", sequenceName, tableName);
        } catch (Exception e) {
            // Log but don't fail the import — sequence drift is recoverable
            log.warn("Failed to reset sequence '{}' for table '{}': {}",
                    sequenceName, tableName, e.getMessage());
        }
    }
}