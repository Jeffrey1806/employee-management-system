package com.jeffrey.ems.service;

import com.jeffrey.ems.dto.EmployeeRequest;
import com.jeffrey.ems.dto.EmployeeResponse;
import com.jeffrey.ems.dto.PageResponse;
import com.jeffrey.ems.exception.DuplicateEmailException;
import com.jeffrey.ems.exception.ResourceNotFoundException;
import com.jeffrey.ems.model.Employee;
import com.jeffrey.ems.repository.EmployeeRepository;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeService {

    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> list(String query, Pageable pageable) {
        Page<Employee> page = (query == null || query.isBlank())
                ? repository.findAll(pageable)
                : repository.search(query.trim(), pageable);
        return PageResponse.from(page.map(EmployeeResponse::from));
    }

    @Transactional(readOnly = true)
    public EmployeeResponse get(Long id) {
        return EmployeeResponse.from(findOrThrow(id));
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        String email = normalizeEmail(request.email());
        if (repository.findByEmailIgnoreCase(email).isPresent()) {
            throw new DuplicateEmailException(email);
        }
        Employee employee = new Employee(
                request.firstName().trim(),
                request.lastName().trim(),
                email,
                request.department().trim(),
                request.designation().trim(),
                request.salary(),
                request.joiningDate());
        return EmployeeResponse.from(repository.save(employee));
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = findOrThrow(id);
        String email = normalizeEmail(request.email());
        repository.findByEmailIgnoreCase(email)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateEmailException(email);
                });

        employee.setFirstName(request.firstName().trim());
        employee.setLastName(request.lastName().trim());
        employee.setEmail(email);
        employee.setDepartment(request.department().trim());
        employee.setDesignation(request.designation().trim());
        employee.setSalary(request.salary());
        employee.setJoiningDate(request.joiningDate());
        return EmployeeResponse.from(repository.save(employee));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(findOrThrow(id));
    }

    private Employee findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee " + id + " not found"));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
