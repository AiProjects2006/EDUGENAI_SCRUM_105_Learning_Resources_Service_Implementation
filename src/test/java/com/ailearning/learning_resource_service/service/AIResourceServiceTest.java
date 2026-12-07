package com.ailearning.learning_resource_service.service;

import com.ailearning.learning_resource_service.dto.request.CreateAIResourceRequest;
import com.ailearning.learning_resource_service.dto.request.UpdateAIResourceRequest;
import com.ailearning.learning_resource_service.dto.response.AIContentResponse;
import com.ailearning.learning_resource_service.dto.response.AIResourceResponse;
import com.ailearning.learning_resource_service.entity.AIResource;
import com.ailearning.learning_resource_service.entity.AIResourceChunk;
import com.ailearning.learning_resource_service.enums.AIResourceStatus;
import com.ailearning.learning_resource_service.enums.AISourceType;
import com.ailearning.learning_resource_service.exception.ResourceNotFoundException;
import com.ailearning.learning_resource_service.repository.AIResourceChunkRepository;
import com.ailearning.learning_resource_service.repository.AIResourceRepository;
import com.ailearning.learning_resource_service.service.RedisCacheService;
import com.ailearning.learning_resource_service.service.impl.AIResourceServiceImpl;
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
class AIResourceServiceTest {

    @Mock private AIResourceRepository aiResourceRepository;
    @Mock private AIResourceChunkRepository chunkRepository;
    @Mock private RedisCacheService redisCacheService;
    @Mock private ObjectMapper objectMapper;
    @InjectMocks private AIResourceServiceImpl aiResourceService;

    private AIResource createAIResource(Long id, AIResourceStatus status) {
        return AIResource.builder()
                .aiResourceId(id)
                .moduleId(10L)
                .title("Deep Learning Notes")
                .description("AI source material")
                .sourceType(AISourceType.PDF)
                .fileUrl("https://example.com/notes.pdf")
                .status(status)
                .build();
    }

    private CreateAIResourceRequest createRequest() {
        CreateAIResourceRequest request = new CreateAIResourceRequest();
        request.setModuleId(10L);
        request.setTitle("Deep Learning Notes");
        request.setDescription("AI source material");
        request.setSourceType(AISourceType.PDF);
        request.setFileUrl("https://example.com/notes.pdf");
        return request;
    }

    private UpdateAIResourceRequest updateRequest() {
        UpdateAIResourceRequest request = new UpdateAIResourceRequest();
        request.setModuleId(10L);
        request.setTitle("Updated Notes");
        request.setDescription("Updated source");
        request.setSourceType(AISourceType.PDF);
        request.setFileUrl("https://example.com/updated.pdf");
        return request;
    }

    @Test
    void shouldCreateAIResourceWithProcessingStatus() {
        when(aiResourceRepository.save(any(AIResource.class)))
                .thenAnswer(invocation -> {
                    AIResource saved = invocation.getArgument(0);
                    saved.setAiResourceId(5L);
                    saved.setStatus(AIResourceStatus.PROCESSING);
                    return saved;
                });

        AIResourceResponse response = aiResourceService.createAIResource(createRequest());

        assertEquals(5L, response.getAiResourceId());
        assertEquals(10L, response.getModuleId());
        assertEquals("Deep Learning Notes", response.getTitle());
        assertEquals(AIResourceStatus.PROCESSING, response.getStatus());
        verify(aiResourceRepository).save(any(AIResource.class));
        verify(redisCacheService).delete("ai_resource:id:5");
        verify(redisCacheService).delete("ai_resource:module:10");
    }

    @Test
    void shouldGetAIResource() {
        when(aiResourceRepository.findById(5L))
                .thenReturn(Optional.of(createAIResource(5L, AIResourceStatus.READY)));

        AIResourceResponse response = aiResourceService.getAIResource(5L);

        assertEquals(5L, response.getAiResourceId());
        assertEquals("Deep Learning Notes", response.getTitle());
        assertEquals(AIResourceStatus.READY, response.getStatus());
    }

    @Test
    void shouldGetAIResourcesByModule() {
        when(aiResourceRepository.findByModuleId(10L))
                .thenReturn(List.of(createAIResource(5L, AIResourceStatus.READY)));

        List<AIResourceResponse> response = aiResourceService.getAIResourcesByModule(10L);

        assertEquals(1, response.size());
        assertEquals(5L, response.get(0).getAiResourceId());
        verify(aiResourceRepository).findByModuleId(10L);
    }

    @Test
    void shouldUpdateAIResourceMetadata() {
        AIResource resource = createAIResource(5L, AIResourceStatus.READY);
        when(aiResourceRepository.findById(5L)).thenReturn(Optional.of(resource));
        when(aiResourceRepository.save(any(AIResource.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AIResourceResponse response = aiResourceService.updateAIResource(5L, updateRequest());

        assertEquals("Updated Notes", response.getTitle());
        assertEquals(10L, response.getModuleId());
        assertEquals(AIResourceStatus.READY, response.getStatus());
        verify(aiResourceRepository).save(resource);
        verify(redisCacheService).delete("ai_content:module:10");
    }

    @Test
    void shouldThrowWhenUpdatingMissingAIResource() {
        when(aiResourceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> aiResourceService.updateAIResource(99L, updateRequest()));
        verify(aiResourceRepository, never()).save(any(AIResource.class));
    }

    @Test
    void shouldUpdateAIResourceStatus() {
        AIResource resource = createAIResource(5L, AIResourceStatus.PROCESSING);
        when(aiResourceRepository.findById(5L)).thenReturn(Optional.of(resource));
        when(aiResourceRepository.save(resource)).thenReturn(resource);

        aiResourceService.updateAIResourceStatus(5L, AIResourceStatus.READY);

        assertEquals(AIResourceStatus.READY, resource.getStatus());
        verify(aiResourceRepository).save(resource);
        verify(redisCacheService).delete("ai_content:module:10");
    }

    @Test
    void shouldThrowWhenUpdatingStatusForMissingAIResource() {
        when(aiResourceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> aiResourceService.updateAIResourceStatus(99L, AIResourceStatus.READY));
        verify(aiResourceRepository, never()).save(any(AIResource.class));
    }

    @Test
    void shouldDeleteAIResourceAndItsChunks() {
        AIResource resource = createAIResource(5L, AIResourceStatus.READY);
        when(aiResourceRepository.findById(5L)).thenReturn(Optional.of(resource));

        aiResourceService.deleteAIResource(5L);

        verify(chunkRepository).deleteByAiResourceAiResourceId(5L);
        verify(aiResourceRepository).delete(resource);
    }

    @Test
    void shouldThrowWhenDeletingMissingAIResource() {
        when(aiResourceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> aiResourceService.deleteAIResource(99L));
        verify(chunkRepository, never()).deleteByAiResourceAiResourceId(99L);
        verify(aiResourceRepository, never()).delete(any(AIResource.class));
    }

    @Test
    void shouldReturnReadyResourceAndItsChunksForModule() {
        AIResource ready = createAIResource(5L, AIResourceStatus.READY);
        AIResourceChunk chunk = AIResourceChunk.builder()
                .id(20L)
                .aiResource(ready)
                .chunkIndex(0)
                .content("Neural networks are made of connected nodes.")
                .pageStart(1)
                .pageEnd(1)
                .sectionTitle("Neural Networks")
                .build();

        when(aiResourceRepository.findByModuleIdAndStatus(10L, AIResourceStatus.READY))
                .thenReturn(List.of(ready));
        when(chunkRepository.findByAiResourceAiResourceIdOrderByChunkIndex(5L))
                .thenReturn(List.of(chunk));

        AIContentResponse response = aiResourceService.getAIContentByModule(10L);

        assertEquals(10L, response.getModuleId());
        assertEquals(1, response.getResources().size());
        assertEquals(5L, response.getResources().get(0).getAiResourceId());
        assertEquals(1, response.getResources().get(0).getChunks().size());
        assertEquals("Neural networks are made of connected nodes.",
                response.getResources().get(0).getChunks().get(0).getContent());
        verify(aiResourceRepository)
                .findByModuleIdAndStatus(10L, AIResourceStatus.READY);
    }

    @Test
    void shouldReturnEmptyContentWhenModuleHasNoReadyResources() {
        when(aiResourceRepository.findByModuleIdAndStatus(10L, AIResourceStatus.READY))
                .thenReturn(List.of());

        AIContentResponse response = aiResourceService.getAIContentByModule(10L);

        assertEquals(10L, response.getModuleId());
        assertTrue(response.getResources().isEmpty());
        verifyNoInteractions(chunkRepository);
    }
}