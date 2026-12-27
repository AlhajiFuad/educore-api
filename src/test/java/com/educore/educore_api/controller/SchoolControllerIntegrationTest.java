
package com.educore.educore_api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SchoolControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void registerSchoolShouldReturnCreatedResponse() throws Exception {

        String requestBody = """
                {
                    "name": "Integration Test School",
                    "email": "integration@school.edu.gh",
                    "phoneNumber": "0201234567",
                    "address": "East Legon",
                    "region": "Greater Accra",
                    "town": "Accra"
                }
                """;

        mockMvc.perform(post("/api/schools")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name")
                        .value("Integration Test School"))
                .andExpect(jsonPath("$.email")
                        .value("integration@school.edu.gh"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void registerSchoolShouldReturnConflictWhenEmailAlreadyExists()
            throws Exception {

        String requestBody = """
                {
                    "name": "Duplicate Test School",
                    "email": "duplicate@school.edu.gh",
                    "phoneNumber": "0201234567",
                    "address": "East Legon",
                    "region": "Greater Accra",
                    "town": "Accra"
                }
                """;

        // First request: register the school successfully.
        mockMvc.perform(post("/api/schools")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated());

        // Second request: use the same email again.
        mockMvc.perform(post("/api/schools")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isConflict());
    }

    @Test
    void registerSchoolShouldReturnBadRequestWhenDataIsInvalid()
            throws Exception {

        String requestBody = """
                {
                    "name": "",
                    "email": "invalid-email",
                    "phoneNumber": "0201234567",
                    "address": "East Legon",
                    "region": "Greater Accra",
                    "town": "Accra"
                }
                """;

        mockMvc.perform(post("/api/schools")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.name").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists());
    }

    @Test
    void getSchoolByIdShouldReturnSchoolWhenFound() throws Exception {

        String requestBody = """
                {
                    "name": "GET Test School",
                    "email": "gettest@school.edu.gh",
                    "phoneNumber": "0201234567",
                    "address": "East Legon",
                    "region": "Greater Accra",
                    "town": "Accra"
                }
                """;

        String response = mockMvc.perform(post("/api/schools")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        long schoolId = Long.parseLong(
                response.split("\"id\":")[1].split(",")[0]);

        // Retrieve the registered school.
        mockMvc.perform(get("/api/schools/{id}", schoolId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(schoolId))
                .andExpect(jsonPath("$.name").value("GET Test School"))
                .andExpect(jsonPath("$.email")
                        .value("gettest@school.edu.gh"));
    }

    @Test
    void getSchoolByIdShouldReturnNotFoundWhenSchoolDoesNotExist()
            throws Exception {

        mockMvc.perform(get("/api/schools/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateSchoolShouldReturnUpdatedSchool() throws Exception {

        String registrationBody = """
                {
                    "name": "Original School",
                    "email": "original@school.edu.gh",
                    "phoneNumber": "0201234567",
                    "address": "East Legon",
                    "region": "Greater Accra",
                    "town": "Accra"
                }
                """;

        // Register the school.
        String response = mockMvc.perform(post("/api/schools")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registrationBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // Extract its ID.
        long schoolId = Long.parseLong(
                response.split("\"id\":")[1].split(",")[0]);

        String updateBody = """
                {
                    "name": "Updated School",
                    "email": "updated@school.edu.gh",
                    "phoneNumber": "0245678901",
                    "address": "Adenta",
                    "region": "Greater Accra",
                    "town": "Adenta"
                }
                """;

        // Update the school.
        mockMvc.perform(put("/api/schools/{id}", schoolId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateBody))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(schoolId))
                .andExpect(jsonPath("$.name").value("Updated School"))
                .andExpect(jsonPath("$.email")
                        .value("updated@school.edu.gh"))
                .andExpect(jsonPath("$.town").value("Adenta"));
    }

    @Test
    void deleteSchoolShouldReturnNoContent() throws Exception {

        String requestBody = """
                {
                    "name": "Delete Test School",
                    "email": "delete@school.edu.gh",
                    "phoneNumber": "0201234567",
                    "address": "East Legon",
                    "region": "Greater Accra",
                    "town": "Accra"
                }
                """;

        // Register a school first.
        String response = mockMvc.perform(post("/api/schools")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // Extract the generated ID.
        long schoolId = Long.parseLong(
                response.split("\"id\":")[1].split(",")[0]);

        // Delete the school.
        mockMvc.perform(delete("/api/schools/{id}", schoolId))
                .andExpect(status().isNoContent());

        // Confirm that the school no longer exists.
        mockMvc.perform(get("/api/schools/{id}", schoolId))
                .andExpect(status().isNotFound());
    }

    private long registerSchool(String name, String email)
            throws Exception {

        String requestBody = """
                {
                    "name": "%s",
                    "email": "%s",
                    "phoneNumber": "0201234567",
                    "address": "East Legon",
                    "region": "Greater Accra",
                    "town": "Accra"
                }
                """.formatted(name, email);

        String response = mockMvc.perform(post("/api/schools")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\"id\"\\s*:\\s*(\\d+)")
                .matcher(response);

        if (!matcher.find()) {
            throw new AssertionError("School ID was not found in response");
        }

        return Long.parseLong(matcher.group(1));
    }

    @Test
    void updateSchoolShouldReturnNotFoundWhenSchoolDoesNotExist()
            throws Exception {

        String requestBody = """
                {
                    "name": "Updated School",
                    "email": "updated@school.edu.gh",
                    "phoneNumber": "0245678901",
                    "address": "Adenta",
                    "region": "Greater Accra",
                    "town": "Adenta"
                }
                """;

        mockMvc.perform(put("/api/schools/999999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateSchoolShouldReturnConflictWhenEmailBelongsToAnotherSchool()
            throws Exception {

        long firstSchoolId = registerSchool(
                "First School",
                "first@school.edu.gh");

        registerSchool(
                "Second School",
                "second@school.edu.gh");

        String updateBody = """
                {
                    "name": "Updated First School",
                    "email": "second@school.edu.gh",
                    "phoneNumber": "0245678901",
                    "address": "Adenta",
                    "region": "Greater Accra",
                    "town": "Adenta"
                }
                """;

        mockMvc.perform(put("/api/schools/{id}", firstSchoolId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateBody))
                .andExpect(status().isConflict());
    }

    @Test
    void deleteSchoolShouldReturnNotFoundWhenSchoolDoesNotExist()
            throws Exception {

        mockMvc.perform(delete("/api/schools/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAllSchoolsShouldReturnPaginatedResults()
            throws Exception {

        registerSchool("List School A", "lista@school.edu.gh");
        registerSchool("List School B", "listb@school.edu.gh");

        mockMvc.perform(get("/api/schools"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name")
                        .value("List School A"))
                .andExpect(jsonPath("$.content[1].name")
                        .value("List School B"));
    }

    @Test
    void searchSchoolsShouldReturnMatchingResults()
            throws Exception {

        registerSchool(
                "Sunrise Academy",
                "sunrise@school.edu.gh");

        registerSchool(
                "Greenfield School",
                "greenfield@school.edu.gh");

        mockMvc.perform(get("/api/schools/search")
                .param("keyword", "sunrise"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name")
                        .value("Sunrise Academy"));
    }
}
