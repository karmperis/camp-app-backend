package com.karmperis.campapp.api;

import com.karmperis.campapp.core.ErrorHandler;
import com.karmperis.campapp.core.exceptions.EntityAlreadyExistsException;
import com.karmperis.campapp.dto.CapabilityInsertDTO;
import com.karmperis.campapp.dto.CapabilityReadOnlyDTO;
import com.karmperis.campapp.service.ICapabilityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * HTTP-level tests for {@link CapabilityRestController}.
 */
@WebMvcTest(CapabilityRestController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ErrorHandler.class)
public class CapabilityRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ICapabilityService capabilityService;

    @Test
    void createCapability_whenDataIsValid_shouldReturnCreatedCapabilityAndLocation()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        CapabilityInsertDTO dto = new CapabilityInsertDTO("ROLE_CREATE", "Create roles");

        CapabilityReadOnlyDTO savedCapability = new CapabilityReadOnlyDTO(uuid, "ROLE_CREATE", "Create roles");

        when(capabilityService.saveCapability(dto)).thenReturn(savedCapability);

        mockMvc.perform(post("/api/v1/capabilities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "ROLE_CREATE", "description": "Create roles"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        HttpHeaders.LOCATION,
                        "http://localhost/api/v1/capabilities/" + uuid
                ))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.uuid").value(uuid.toString()))
                .andExpect(jsonPath("$.name").value("ROLE_CREATE"))
                .andExpect(jsonPath("$.description").value("Create roles"));

        verify(capabilityService).saveCapability(dto);
    }

    @Test
    void createCapability_whenNameIsBlank_shouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(post("/api/v1/capabilities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "", "description": "Create roles"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("CapabilityValidationError"))
                .andExpect(jsonPath("$.message").value("Invalid capability data"))
                .andExpect(jsonPath("$.errors.name").isNotEmpty());

        verifyNoInteractions(capabilityService);
    }

    @Test
    void createCapability_whenDescriptionExceedsMaxLength_shouldReturnBadRequest()
            throws Exception {

        String description = "a".repeat(256);

        mockMvc.perform(post("/api/v1/capabilities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "ROLE_CREATE", "description": "%s"}
                                """.formatted(description)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("CapabilityValidationError"))
                .andExpect(jsonPath("$.message").value("Invalid capability data"))
                .andExpect(jsonPath("$.errors.description").isNotEmpty());

        verifyNoInteractions(capabilityService);
    }

    @Test
    void createCapability_whenJsonIsMalformed_shouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(post("/api/v1/capabilities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "ROLE_CREATE"
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.message").value("Request body is missing or contains invalid JSON."));

        verifyNoInteractions(capabilityService);
    }

    @Test
    void createCapability_whenRequestBodyIsMissing_shouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(post("/api/v1/capabilities")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.message").value("Request body is missing or contains invalid JSON."));

        verifyNoInteractions(capabilityService);
    }

    @Test
    void createCapability_whenNameAlreadyExists_shouldReturnConflict()
            throws Exception {

        CapabilityInsertDTO dto = new CapabilityInsertDTO("ROLE_CREATE", "Create roles");

        String message = "Capability with name ROLE_CREATE already exists";

        EntityAlreadyExistsException exception = new EntityAlreadyExistsException("Capability", message);

        when(capabilityService.saveCapability(dto)).thenThrow(exception);

        mockMvc.perform(post("/api/v1/capabilities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "ROLE_CREATE", "description": "Create roles"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(capabilityService).saveCapability(dto);
    }
}