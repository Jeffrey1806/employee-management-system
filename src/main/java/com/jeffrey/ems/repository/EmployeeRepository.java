package com.jeffrey.ems.repository;

import com.jeffrey.ems.model.Employee;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmailIgnoreCase(String email);

    /** Case-insensitive search across the main text columns. */
    @Query("""
            select e from Employee e
            where lower(e.firstName) like lower(concat('%', :q, '%'))
               or lower(e.lastName) like lower(concat('%', :q, '%'))
               or lower(e.email) like lower(concat('%', :q, '%'))
               or lower(e.department) like lower(concat('%', :q, '%'))
               or lower(e.designation) like lower(concat('%', :q, '%'))
            """)
    Page<Employee> search(@Param("q") String q, Pageable pageable);
}
