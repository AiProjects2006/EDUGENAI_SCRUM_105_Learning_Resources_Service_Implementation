package com.ailearning.learning_resource_service.repository;

import com.ailearning.learning_resource_service.entity.AIResource;
import com.ailearning.learning_resource_service.entity.AIResourceChunk;
import com.ailearning.learning_resource_service.entity.StudentResource;
import com.ailearning.learning_resource_service.enums.AIResourceStatus;
import com.ailearning.learning_resource_service.enums.AISourceType;
import com.ailearning.learning_resource_service.enums.ResourceStatus;
import com.ailearning.learning_resource_service.enums.ResourceType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class ResourceRepositoryIntegrationTest {

    @Autowired private StudentResourceRepository studentResourceRepository;
    @Autowired private AIResourceRepository aiResourceRepository;
    @Autowired private AIResourceChunkRepository chunkRepository;

    @Test
    void shouldPersistAndFindStudentResourcesByModule() {
        StudentResource resource = StudentResource.builder()
                .moduleId(12L)
                .title("Module Notes")
                .resourceType(ResourceType.NOTE)
                .content("Notes content")
                .status(ResourceStatus.ACTIVE)
                .build();

        studentResourceRepository.saveAndFlush(resource);

        List<StudentResource> found = studentResourceRepository.findByModuleId(12L);

        assertEquals(1, found.size());
        assertEquals("Module Notes", found.get(0).getTitle());
        assertNotNull(found.get(0).getResourceId());
    }

    @Test
    void shouldPersistAndFindReadyAIResourcesByModule() {
        AIResource resource = AIResource.builder()
                .moduleId(22L)
                .title("AI Source")
                .sourceType(AISourceType.TEXT)
                .status(AIResourceStatus.READY)
                .build();

        aiResourceRepository.saveAndFlush(resource);

        List<AIResource> found =
                aiResourceRepository.findByModuleIdAndStatus(22L, AIResourceStatus.READY);

        assertEquals(1, found.size());
        assertEquals("AI Source", found.get(0).getTitle());
        assertEquals(AIResourceStatus.READY, found.get(0).getStatus());
    }

    @Test
    void shouldPersistAndRetrieveChunksByChunkIndex() {
        AIResource resource = aiResourceRepository.saveAndFlush(
                AIResource.builder()
                        .moduleId(33L)
                        .title("Chunk Source")
                        .sourceType(AISourceType.TEXT)
                        .status(AIResourceStatus.READY)
                        .build()
        );

        AIResourceChunk second = AIResourceChunk.builder()
                .aiResource(resource)
                .chunkIndex(1)
                .content("Second chunk")
                .build();

        AIResourceChunk first = AIResourceChunk.builder()
                .aiResource(resource)
                .chunkIndex(0)
                .content("First chunk")
                .build();

        chunkRepository.save(second);
        chunkRepository.saveAndFlush(first);

        List<AIResourceChunk> found =
                chunkRepository.findByAiResourceAiResourceIdOrderByChunkIndex(
                        resource.getAiResourceId());

        assertEquals(2, found.size());
        assertEquals(0, found.get(0).getChunkIndex());
        assertEquals("First chunk", found.get(0).getContent());
        assertEquals(1, found.get(1).getChunkIndex());
    }
}