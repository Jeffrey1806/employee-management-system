package com.jeffrey.ems.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.jeffrey.ems.model.Employee;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@DataJpaTest
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository repository;

    @BeforeEach
    void setUp() {
        repository.save(new Employee("Priya", "Nair", "priya@example.com", "Engineering",
                "DevOps Engineer", new BigDecimal("900000.00"), LocalDate.of(2021, 3, 1)));
        repository.save(new Employee("Rohan", "Mehta", "rohan@example.com", "Finance",
                "Analyst", new BigDecimal("600000.00"), LocalDate.of(2023, 1, 9)));
    }

    @Test
    void searchIsCaseInsensitiveAndMatchesDepartment() {
        Page<Employee> result = repository.search("engineer", PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getFirstName()).isEqualTo("Priya");
    }

    @Test
    void searchMatchesEmail() {
        Page<Employee> result = repository.search("ROHAN@", PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void findByEmailIgnoreCaseWorks() {
        assertThat(repository.findByEmailIgnoreCase("PRIYA@EXAMPLE.COM")).isPresent();
        assertThat(repository.findByEmailIgnoreCase("nobody@example.com")).isEmpty();
    }
}
