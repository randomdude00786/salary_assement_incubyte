package com.acme.salary.repository;

import com.acme.salary.entity.Employee;
import com.acme.salary.repository.projection.EmployeeSalaryProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    Optional<Employee> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    List<Employee> findByActiveTrue();

    List<Employee> findByDepartmentIgnoreCaseAndActiveTrue(String department);

    @Query("SELECT e.id AS id, e.firstName AS firstName, e.lastName AS lastName, e.email AS email, " +
           "e.salary AS salary, e.currency AS currency, " +
           "e.department AS department, e.country AS country, e.role AS role, e.active AS active " +
           "FROM Employee e WHERE e.active = true")
    List<EmployeeSalaryProjection> findAllProjectedByActiveTrue();

    @Query("SELECT e.id AS id, e.firstName AS firstName, e.lastName AS lastName, e.email AS email, " +
           "e.salary AS salary, e.currency AS currency, " +
           "e.department AS department, e.country AS country, e.role AS role, e.active AS active " +
           "FROM Employee e WHERE LOWER(e.department) = LOWER(:department) AND e.active = true")
    List<EmployeeSalaryProjection> findProjectedByDepartmentIgnoreCaseAndActiveTrue(@Param("department") String department);

    long countByActiveTrue();

    long countByDepartmentIgnoreCaseAndActiveTrue(String department);

    @Query("SELECT DISTINCT e.department FROM Employee e WHERE e.active = true ORDER BY e.department ASC")
    List<String> findDistinctDepartments();

    @Query("SELECT DISTINCT e.country FROM Employee e WHERE e.active = true ORDER BY e.country ASC")
    List<String> findDistinctCountries();

    @Query("SELECT DISTINCT e.role FROM Employee e WHERE e.active = true ORDER BY e.role ASC")
    List<String> findDistinctRoles();

    @Query("SELECT DISTINCT e.currency FROM Employee e WHERE e.active = true ORDER BY e.currency ASC")
    List<String> findDistinctCurrencies();
}
