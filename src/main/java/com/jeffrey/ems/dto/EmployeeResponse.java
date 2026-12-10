package com.jeffrey.ems.dto;

import com.jeffrey.ems.model.Employee;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EmployeeResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String department,
        String designation,
        BigDecimal salary,
        LocalDate joiningDate) {

    public static EmployeeResponse from(Employee e) {
        return new EmployeeResponse(e.getId(), e.getFirstName(), e.getLastName(), e.getEmail(),
                e.getDepartment(), e.getDesignation(), e.getSalary(), e.getJoiningDate());
    }
}
