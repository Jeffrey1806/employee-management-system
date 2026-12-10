package com.jeffrey.ems.config;

import com.jeffrey.ems.model.AppUser;
import com.jeffrey.ems.model.Employee;
import com.jeffrey.ems.model.Role;
import com.jeffrey.ems.repository.AppUserRepository;
import com.jeffrey.ems.repository.EmployeeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Seeds demo accounts and sample employees on startup (disable with app.seed.enabled=false). */
@Configuration
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataLoader {

    @Bean
    CommandLineRunner seedData(AppUserRepository users,
                               EmployeeRepository employees,
                               PasswordEncoder encoder,
                               @Value("${app.seed.admin-password:admin123}") String adminPassword,
                               @Value("${app.seed.user-password:user123}") String userPassword) {
        return args -> {
            if (users.findByUsername("admin").isEmpty()) {
                users.save(new AppUser("admin", encoder.encode(adminPassword), Role.ADMIN));
            }
            if (users.findByUsername("user").isEmpty()) {
                users.save(new AppUser("user", encoder.encode(userPassword), Role.USER));
            }
            if (employees.count() == 0) {
                employees.saveAll(List.of(
                        new Employee("Aarav", "Sharma", "aarav.sharma@example.com", "Engineering",
                                "Backend Developer", new BigDecimal("850000.00"), LocalDate.of(2022, 6, 15)),
                        new Employee("Priya", "Nair", "priya.nair@example.com", "Engineering",
                                "DevOps Engineer", new BigDecimal("920000.00"), LocalDate.of(2021, 3, 1)),
                        new Employee("Karthik", "Raman", "karthik.raman@example.com", "Data Science",
                                "ML Engineer", new BigDecimal("1050000.00"), LocalDate.of(2020, 11, 20)),
                        new Employee("Meena", "Iyer", "meena.iyer@example.com", "Human Resources",
                                "HR Manager", new BigDecimal("780000.00"), LocalDate.of(2019, 8, 5)),
                        new Employee("Rohan", "Mehta", "rohan.mehta@example.com", "Finance",
                                "Financial Analyst", new BigDecimal("690000.00"), LocalDate.of(2023, 1, 9)),
                        new Employee("Divya", "Krishnan", "divya.krishnan@example.com", "Quality Assurance",
                                "QA Engineer", new BigDecimal("620000.00"), LocalDate.of(2023, 7, 24))));
            }
        };
    }
}
