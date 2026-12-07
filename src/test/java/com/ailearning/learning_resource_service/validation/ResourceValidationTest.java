package com.ailearning.learning_resource_service.validation;

import com.ailearning.learning_resource_service.dto.request.CreateAIResourceRequest;
import com.ailearning.learning_resource_service.dto.request.CreateStudentResourceRequest;
import com.ailearning.learning_resource_service.enums.AISourceType;
import com.ailearning.learning_resource_service.enums.ResourceType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResourceValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    private CreateStudentResourceRequest studentRequest(ResourceType type) {
        CreateStudentResourceRequest request = new CreateStudentResourceRequest();
        request.setModuleId(1L);
        request.setTitle("Test resource");
        request.setResourceType(type);
        return request;
    }

    private CreateAIResourceRequest aiRequest(AISourceType type) {
        CreateAIResourceRequest request = new CreateAIResourceRequest();
        request.setModuleId(1L);
        request.setTitle("Test AI resource");
        request.setSourceType(type);
        return request;
    }

    @Test
    void noteWithoutContentShouldBeInvalid() {
        var violations = validator.validate(studentRequest(ResourceType.NOTE));
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("content")));
    }

    @Test
    void noteWithContentShouldBeValid() {
        CreateStudentResourceRequest request = studentRequest(ResourceType.NOTE);
        request.setContent("Learning notes");
        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void linkWithoutUrlShouldBeInvalid() {
        var violations = validator.validate(studentRequest(ResourceType.LINK));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("fileUrl")));
    }

    @Test
    void pdfWithoutUrlOrExternalIdShouldBeInvalid() {
        var violations = validator.validate(studentRequest(ResourceType.PDF));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("fileUrl")));
    }

    @Test
    void pdfWithExternalIdShouldBeValid() {
        CreateStudentResourceRequest request = studentRequest(ResourceType.PDF);
        request.setExternalFileId("drive-file-123");
        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void aiPdfWithoutUrlOrExternalIdShouldBeInvalid() {
        var violations = validator.validate(aiRequest(AISourceType.PDF));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("fileUrl")));
    }

    @Test
    void aiDocxWithExternalIdShouldBeValid() {
        CreateAIResourceRequest request = aiRequest(AISourceType.DOCX);
        request.setExternalFileId("drive-docx-123");
        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void webPageWithoutUrlShouldBeInvalid() {
        var violations = validator.validate(aiRequest(AISourceType.WEB_PAGE));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("fileUrl")));
    }

    @Test
    void webPageWithUrlShouldBeValid() {
        CreateAIResourceRequest request = aiRequest(AISourceType.WEB_PAGE);
        request.setFileUrl("https://example.com/learning");
        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void textSourceDoesNotRequireFileUrl() {
        assertTrue(validator.validate(aiRequest(AISourceType.TEXT)).isEmpty());
    }

    @Test
    void missingCommonRequiredFieldsShouldBeInvalid() {
        CreateStudentResourceRequest request = new CreateStudentResourceRequest();
        assertFalse(validator.validate(request).isEmpty());
    }
}