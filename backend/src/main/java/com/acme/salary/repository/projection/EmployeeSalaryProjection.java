package com.acme.salary.repository.projection;

import java.math.BigDecimal;

public interface EmployeeSalaryProjection {
    Long getId();
    String getFirstName();
    String getLastName();
    String getEmail();
    BigDecimal getSalary();
    String getCurrency();
    String getDepartment();
    String getCountry();
    String getRole();
    boolean isActive();
}
