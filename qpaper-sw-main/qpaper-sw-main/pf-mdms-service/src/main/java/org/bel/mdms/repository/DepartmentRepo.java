package org.bel.mdms.repository;

import org.bel.mdms.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepo extends JpaRepository<Department, String> {

}
