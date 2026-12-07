package com.ailearning.learning_resource_service.service;

import com.ailearning.learning_resource_service.dto.request.CreateStudentResourceRequest;
import com.ailearning.learning_resource_service.dto.request.UpdateStudentResourceRequest;
import com.ailearning.learning_resource_service.dto.response.StudentResourceResponse;
import com.ailearning.learning_resource_service.entity.StudentResource;
import com.ailearning.learning_resource_service.enums.ResourceStatus;
import com.ailearning.learning_resource_service.enums.ResourceType;
import com.ailearning.learning_resource_service.exception.ResourceNotFoundException;
import com.ailearning.learning_resource_service.repository.StudentResourceRepository;
import com.ailearning.learning_resource_service.service.RedisCacheService;
import com.ailearning.learning_resource_service.service.impl.StudentResourceServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentResourceServiceTest {

    @Mock private StudentResourceRepository resourceRepository;
    @Mock private RedisCacheService redisCacheService;
    @Mock private ObjectMapper objectMapper;
    @InjectMocks private StudentResourceServiceImpl resourceService;

    private StudentResource createResource() {
        return StudentResource.builder()
                .resourceId(1L)
                .moduleId(10L)
                .title("Introduction to AI")
                .description("AI learning notes")
                .resourceType(ResourceType.NOTE)
                .content("Artificial intelligence basics")
                .status(ResourceStatus.ACTIVE)
                .build();
    }

    private CreateStudentResourceRequest createRequest() {
        CreateStudentResourceRequest request = new CreateStudentResourceRequest();
        request.setModuleId(10L);
        request.setTitle("Introduction to AI");
        request.setDescription("AI learning notes");
        request.setResourceType(ResourceType.NOTE);
        request.setContent("Artificial intelligence basics");
        return request;
    }

    private UpdateStudentResourceRequest updateRequest() {
        UpdateStudentResourceRequest request = new UpdateStudentResourceRequest();
        request.setModuleId(11L);
        request.setTitle("Updated AI Notes");
        request.setDescription("Updated description");
        request.setResourceType(ResourceType.NOTE);
        request.setContent("Updated content");
        return request;
    }

    @Test
    void shouldCreateStudentResource() {
        when(resourceRepository.save(any(StudentResource.class)))
                .thenAnswer(invocation -> {
                    StudentResource saved = invocation.getArgument(0);
                    saved.setResourceId(1L);
                    saved.setStatus(ResourceStatus.ACTIVE);
                    return saved;
                });

        StudentResourceResponse response = resourceService.createResource(createRequest());

        assertEquals(1L, response.getResourceId());
        assertEquals(10L, response.getModuleId());
        assertEquals("Introduction to AI", response.getTitle());
        assertEquals(ResourceType.NOTE, response.getResourceType());
        assertEquals(ResourceStatus.ACTIVE, response.getStatus());
        verify(resourceRepository).save(any(StudentResource.class));
        verify(redisCacheService).delete("resource:id:1");
        verify(redisCacheService).delete("resource:module:10");
    }

    @Test
    void shouldGetStudentResource() {
        when(resourceRepository.findById(1L)).thenReturn(Optional.of(createResource()));

        StudentResourceResponse response = resourceService.getResource(1L);

        assertEquals(1L, response.getResourceId());
        assertEquals(10L, response.getModuleId());
        assertEquals("Introduction to AI", response.getTitle());
        assertEquals("Artificial intelligence basics", response.getContent());
        verify(resourceRepository).findById(1L);
    }

    @Test
    void shouldThrowWhenGettingMissingStudentResource() {
        when(resourceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> resourceService.getResource(99L));
        verify(resourceRepository, never()).save(any(StudentResource.class));
    }

    @Test
    void shouldGetResourcesByModule() {
        when(resourceRepository.findByModuleId(10L)).thenReturn(List.of(createResource()));

        List<StudentResourceResponse> response = resourceService.getResourcesByModule(10L);

        assertEquals(1, response.size());
        assertEquals(10L, response.get(0).getModuleId());
        assertEquals("Introduction to AI", response.get(0).getTitle());
        verify(resourceRepository).findByModuleId(10L);
    }

    @Test
    void shouldUpdateStudentResource() {
        StudentResource resource = createResource();
        when(resourceRepository.findById(1L)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(any(StudentResource.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StudentResourceResponse response = resourceService.updateResource(1L, updateRequest());

        assertEquals("Updated AI Notes", response.getTitle());
        assertEquals(11L, response.getModuleId());
        assertEquals("Updated content", response.getContent());
        verify(resourceRepository).save(resource);
        verify(redisCacheService).delete("resource:id:1");
        verify(redisCacheService).delete("resource:module:11");
    }

    @Test
    void shouldThrowWhenUpdatingMissingStudentResource() {
        when(resourceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> resourceService.updateResource(99L, updateRequest()));
        verify(resourceRepository, never()).save(any(StudentResource.class));
    }

    @Test
    void shouldDeleteStudentResource() {
        when(resourceRepository.findById(1L)).thenReturn(Optional.of(createResource()));

        resourceService.deleteResource(1L);

        verify(resourceRepository).delete(any(StudentResource.class));
        verify(redisCacheService).delete("resource:id:1");
        verify(redisCacheService).delete("resource:module:10");
    }

    @Test
    void shouldThrowWhenDeletingMissingStudentResource() {
        when(resourceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> resourceService.deleteResource(99L));
        verify(resourceRepository, never()).delete(any(StudentResource.class));
    }
}