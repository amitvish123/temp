package org.bel.reports.repo;

import org.bel.reports.entity.PfUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface PfUserRepository extends JpaRepository<PfUser, UUID> {
    Optional<PfUser> findByUuid(UUID uuid);
}