package com.ailearning.learning_resource_service.service;

import com.ailearning.learning_resource_service.dto.request.CreateAIResourceChunkRequest;
import com.ailearning.learning_resource_service.dto.response.AIResourceChunkResponse;
import com.ailearning.learning_resource_service.entity.AIResource;
import com.ailearning.learning_resource_service.entity.AIResourceChunk;
import com.ailearning.learning_resource_service.enums.AIResourceStatus;
import com.ailearning.learning_resource_service.enums.AISourceType;
import com.ailearning.learning_resource_service.exception.ResourceNotFoundException;
import com.ailearning.learning_resource_service.repository.AIResourceChunkRepository;
import com.ailearning.learning_resource_service.repository.AIResourceRepository;
import com.ailearning.learning_resource_service.service.impl.AIResourceChunkServiceImpl;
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
class AIResourceChunkServiceTest {

    @Mock private AIResourceChunkRepository chunkRepository;
    @Mock private AIResourceRepository aiResourceRepository;
    @InjectMocks private AIResourceChunkServiceImpl chunkService;

    private AIResource createAIResource() {
        return AIResource.builder()
                .aiResourceId(5L)
                .moduleId(10L)
                .title("AI Notes")
                .sourceType(AISourceType.PDF)
                .status(AIResourceStatus.READY)
                .build();
    }

    private CreateAIResourceChunkRequest createRequest() {
        CreateAIResourceChunkRequest request = new CreateAIResourceChunkRequest();
        request.setChunkIndex(0);
        request.setContent("AI is a field of computer science.");
        request.setPageStart(1);
        request.setPageEnd(1);
        request.setSectionTitle("Introduction");
        return request;
    }

    @Test
    void shouldCreateChunkForExistingAIResource() {
        AIResource resource = createAIResource();
        when(aiResourceRepository.findById(5L)).thenReturn(Optional.of(resource));
        when(chunkRepository.save(any(AIResourceChunk.class)))
                .thenAnswer(invocation -> {
                    AIResourceChunk saved = invocation.getArgument(0);
                    saved.setId(20L);
                    return saved;
                });

        AIResourceChunkResponse response = chunkService.createChunk(5L, createRequest());

        assertEquals(20L, response.getId());
        assertEquals(5L, response.getAiResourceId());
        assertEquals(0, response.getChunkIndex());
        assertEquals("AI is a field of computer science.", response.getContent());
        assertEquals(1, response.getPageStart());
        assertEquals("Introduction", response.getSectionTitle());
        verify(chunkRepository).save(any(AIResourceChunk.class));
    }

    @Test
    void shouldThrowWhenCreatingChunkForMissingAIResource() {
        when(aiResourceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> chunkService.createChunk(99L, createRequest()));

        verify(chunkRepository, never()).save(any(AIResourceChunk.class));
    }

    @Test
    void shouldGetChunksInRepositoryOrder() {
        AIResource resource = createAIResource();
        AIResourceChunk first = AIResourceChunk.builder()
                .id(20L).aiResource(resource).chunkIndex(0)
                .content("First section").build();
        AIResourceChunk second = AIResourceChunk.builder()
                .id(21L).aiResource(resource).chunkIndex(1)
                .content("Second section").build();

        when(aiResourceRepository.existsById(5L)).thenReturn(true);
        when(chunkRepository.findByAiResourceAiResourceIdOrderByChunkIndex(5L))
                .thenReturn(List.of(first, second));

        List<AIResourceChunkResponse> response = chunkService.getChunks(5L);

        assertEquals(2, response.size());
        assertEquals(0, response.get(0).getChunkIndex());
        assertEquals("First section", response.get(0).getContent());
        assertEquals(1, response.get(1).getChunkIndex());
        assertEquals("Second section", response.get(1).getContent());
    }

    @Test
    void shouldThrowWhenGettingChunksForMissingAIResource() {
        when(aiResourceRepository.existsById(99L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> chunkService.getChunks(99L));

        verify(chunkRepository, never())
                .findByAiResourceAiResourceIdOrderByChunkIndex(99L);
    }
}