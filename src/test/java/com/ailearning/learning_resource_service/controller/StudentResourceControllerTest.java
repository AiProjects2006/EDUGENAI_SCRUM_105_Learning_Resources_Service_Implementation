package com.ailearning.learning_resource_service.controller;

import com.ailearning.learning_resource_service.dto.response.StudentResourceResponse;
import com.ailearning.learning_resource_service.enums.ResourceStatus;
import com.ailearning.learning_resource_service.enums.ResourceType;
import com.ailearning.learning_resource_service.exception.ResourceNotFoundException;
import com.ailearning.learning_resource_service.service.StudentResourceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StudentResourceController.class)
class StudentResourceControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean private StudentResourceService studentResourceService;

    @Test
    void shouldCreateValidStudentResource() throws Exception {
        when(studentResourceService.createResource(any()))
                .thenReturn(StudentResourceResponse.builder()
                        .resourceId(1L)
                        .moduleId(10L)
                        .title("AI Notes")
                        .resourceType(ResourceType.NOTE)
                        .content("AI basics")
                        .status(ResourceStatus.ACTIVE)
                        .build());

        mockMvc.perform(post("/api/resources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "moduleId": 10,
                                  "title": "AI Notes",
                                  "resourceType": "NOTE",
                                  "content": "AI basics"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resourceId").value(1))
                .andExpect(jsonPath("$.title").value("AI Notes"));

        verify(studentResourceService).createResource(any());
    }

    @Test
    void shouldReturnBadRequestWhenNoteContentIsMissing() throws Exception {
        mockMvc.perform(post("/api/resources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "moduleId": 10,
                                  "title": "AI Notes",
                                  "resourceType": "NOTE"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(studentResourceService);
    }

    @Test
    void shouldReturnNotFoundWhenResourceDoesNotExist() throws Exception {
        when(studentResourceService.getResource(99L))
                .thenThrow(new ResourceNotFoundException(
                        "Student resource not found with id: 99"));

        mockMvc.perform(get("/api/resources/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Student resource not found with id: 99"));
    }
}