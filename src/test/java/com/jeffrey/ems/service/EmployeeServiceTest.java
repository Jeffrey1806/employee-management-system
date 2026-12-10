package com.jeffrey.ems.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.jeffrey.ems.dto.EmployeeRequest;
import com.jeffrey.ems.dto.EmployeeResponse;
import com.jeffrey.ems.exception.DuplicateEmailException;
import com.jeffrey.ems.exception.ResourceNotFoundException;
import com.jeffrey.ems.model.Employee;
import com.jeffrey.ems.repository.EmployeeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository repository;

    @InjectMocks
    private EmployeeService service;

    private EmployeeRequest request(String email) {
        return new EmployeeRequest("Asha", "Rao", email, "Engineering", "Developer",
                new BigDecimal("500000.00"), LocalDate.of(2024, 1, 15));
    }

    private Employee existing(String email) {
        return new Employee("Old", "Name", email, "Finance", "Analyst",
                new BigDecimal("400000.00"), LocalDate.of(2020, 5, 1));
    }

    @Test
    void createNormalizesEmailAndSaves() {
        when(repository.findByEmailIgnoreCase("asha@example.com")).thenReturn(Optional.empty());
        when(repository.save(any(Employee.class))).thenAnswer(inv -> inv.getArgument(0));

        EmployeeResponse response = service.create(request("  Asha@Example.com "));

        assertThat(response.email()).isEqualTo("asha@example.com");
        assertThat(response.firstName()).isEqualTo("Asha");
    }

    @Test
    void createRejectsDuplicateEmail() {
        when(repository.findByEmailIgnoreCase("asha@example.com"))
                .thenReturn(Optional.of(existing("asha@example.com")));

        assertThatThrownBy(() -> service.create(request("asha@example.com")))
                .isInstanceOf(DuplicateEmailException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void getThrowsWhenMissing() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void deleteThrowsWhenMissing() {
        when(repository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(7L)).isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).delete(any());
    }
}
