package com.jeffrey.ems.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** End-to-end API tests: security rules, validation, CRUD and search (uses the in-memory H2 database). */
@SpringBootTest
@AutoConfigureMockMvc
class EmployeeControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static String uniqueEmail() {
        return "test-" + UUID.randomUUID() + "@example.com";
    }

    private static String payload(String email, String department) {
        return """
                {"firstName":"Test","lastName":"User","email":"%s","department":"%s",
                 "designation":"Tester","salary":50000.00,"joiningDate":"2024-01-15"}
                """.formatted(email, department);
    }

    private long createAsAdmin(String email, String department) throws Exception {
        String body = mockMvc.perform(post("/api/employees")
                        .with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(email, department)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("id").asLong();
    }

    @Test
    void requestWithoutCredentialsIsRejected() throws Exception {
        mockMvc.perform(get("/api/employees")).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mockMvc.perform(get("/api/employees").with(httpBasic("admin", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userCanReadButNotCreate() throws Exception {
        mockMvc.perform(get("/api/employees").with(httpBasic("user", "user123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        mockMvc.perform(post("/api/employees")
                        .with(httpBasic("user", "user123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(uniqueEmail(), "QA")))
                .andExpect(status().isForbidden());
    }

    @Test
    void meEndpointReportsRoles() throws Exception {
        mockMvc.perform(get("/api/me").with(httpBasic("admin", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is("admin")))
                .andExpect(jsonPath("$.roles", hasItem("ADMIN")));
    }

    @Test
    void adminCanCreateUpdateAndDelete() throws Exception {
        String email = uniqueEmail();
        long id = createAsAdmin(email, "Research");

        String updated = payload(email, "Operations");
        mockMvc.perform(put("/api/employees/" + id)
                        .with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updated))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.department", is("Operations")));

        mockMvc.perform(delete("/api/employees/" + id).with(httpBasic("admin", "admin123")))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/employees/" + id).with(httpBasic("admin", "admin123")))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailIsRejectedWithConflict() throws Exception {
        String email = uniqueEmail();
        createAsAdmin(email, "Support");

        mockMvc.perform(post("/api/employees")
                        .with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(email.toUpperCase(), "Support")))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidPayloadReturnsFieldErrors() throws Exception {
        String bad = """
                {"firstName":"","lastName":"User","email":"not-an-email","department":"QA",
                 "designation":"Tester","salary":-5,"joiningDate":"2024-01-15"}
                """;
        mockMvc.perform(post("/api/employees")
                        .with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bad))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.salary").exists());
    }

    @Test
    void searchFindsEmployeeByDepartment() throws Exception {
        String department = "Dept" + UUID.randomUUID().toString().substring(0, 8);
        createAsAdmin(uniqueEmail(), department);

        mockMvc.perform(get("/api/employees")
                        .param("q", department.toLowerCase())
                        .with(httpBasic("user", "user123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].department", is(department)));
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
