// SubSubjectRepository.java
package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.Subject;
import com.examcontest.qpc.entity.SubSubject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SubSubjectRepository extends JpaRepository<SubSubject, Long> {
    Optional<SubSubject> findByNameAndSubject(String name, Subject subject);

    void deleteAllBySubjectId(Long aLong);
}