package org.bel.mdms.repository;
import java.util.List;
import java.util.UUID;

import org.bel.mdms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserRepo extends JpaRepository<User, UUID> {

	@Query("SELECT u FROM User u WHERE u.username NOT LIKE :prefix%")
	List<User> findByUsernameNotStartingWith(String prefix);
	
}
