package org.bel.census.employee.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.bel.census.employee.entity.UserAllotment;
import org.bel.userservice.dto.UserDtlsProjection;
import org.bel.userservice.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface EmployeeRepository  extends JpaRepository<UserAllotment, UUID>, JpaSpecificationExecutor<UserAllotment> {
	
	@Query("SELECT u FROM User u WHERE u.uuid = :uuid")
	Optional<User> findByUserUuid(@Param("uuid")UUID userUuid);
	
	@Query("SELECT e FROM UserAllotment e " +
	           "LEFT JOIN FETCH e.userDetails ud " +
	           "WHERE (:firstName IS NULL OR ud.firstName = :firstName) " +
	           "AND (:lastName IS NULL OR ud.lastName = :lastName) " +
	           "AND (:phoneNo IS NULL OR ud.phoneNo = :phoneNo) " +
	           "AND (:emailId IS NULL OR ud.emailId = :emailId) " +
	           "AND (:lgdCode IS NULL OR e.lgd_code = :lgdCode)")
	    Page<UserAllotment> searchEmployeesWithCriteria(
	        @Param("firstName") String firstName,
	        @Param("lastName") String lastName,
	        @Param("phoneNo") String phoneNo,
	        @Param("emailId") String emailId,
	        @Param("lgdCode") String lgdCode,
	        Pageable pageable
	    );

}
