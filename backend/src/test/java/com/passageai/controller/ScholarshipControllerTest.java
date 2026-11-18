package com.passageai.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import com.passageai.dto.PagedResponse;
import com.passageai.repository.UserRepository;
import com.passageai.service.ScholarshipService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ScholarshipController.class)
class ScholarshipControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    ScholarshipService scholarshipService;

    @MockBean
    UserRepository userRepository;

    @Test
    void listScholarships_publicEndpoint_returns200() throws Exception {
        when(scholarshipService.list(isNull(), isNull(), isNull(), isNull(),
                eq(0), eq(12), isNull()))
                .thenReturn(PagedResponse.of(List.of(), 0, 12, 0L));

        mockMvc.perform(get("/api/v1/scholarships"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.page").value(0));
    }

    @Test
    void compareScholarships_tooManyIds_returns400() throws Exception {
        when(scholarshipService.compare(any(), isNull()))
                .thenThrow(new IllegalArgumentException("Cannot compare more than 4 scholarships at once."));

        mockMvc.perform(get("/api/v1/scholarships/compare")
                .param("ids", "00000000-0000-0000-0000-000000000001",
                              "00000000-0000-0000-0000-000000000002",
                              "00000000-0000-0000-0000-000000000003",
                              "00000000-0000-0000-0000-000000000004",
                              "00000000-0000-0000-0000-000000000005"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void savedScholarships_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/me/saved-scholarships"))
                .andExpect(status().isUnauthorized());
    }
}
