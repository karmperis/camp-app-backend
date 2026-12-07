package com.karmperis.campapp.api;

import com.karmperis.campapp.core.ErrorHandler;
import com.karmperis.campapp.core.exceptions.EntityAlreadyExistsException;
import com.karmperis.campapp.core.exceptions.EntityInvalidArgumentException;
import com.karmperis.campapp.core.exceptions.EntityNotFoundException;
import com.karmperis.campapp.core.exceptions.OperationNotAllowedException;
import com.karmperis.campapp.dto.CapabilityEditDTO;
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

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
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

    @Test
    void getCapabilityByUuid_whenCapabilityExists_shouldReturnCapability()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        CapabilityReadOnlyDTO capability = new CapabilityReadOnlyDTO(uuid, "ROLE_CREATE", "Create roles");

        when(capabilityService.findCapabilityByUuid(uuid)).thenReturn(capability);

        mockMvc.perform(get("/api/v1/capabilities/{uuid}", uuid))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.uuid").value(uuid.toString()))
                .andExpect(jsonPath("$.name").value("ROLE_CREATE"))
                .andExpect(jsonPath("$.description").value("Create roles"));

        verify(capabilityService).findCapabilityByUuid(uuid);
    }

    @Test
    void getCapabilityByUuid_whenCapabilityDoesNotExist_shouldReturnNotFound()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        String message = "Capability with UUID " + uuid + " not found";

        EntityNotFoundException exception = new EntityNotFoundException("Capability", message);

        when(capabilityService.findCapabilityByUuid(uuid)).thenThrow(exception);

        mockMvc.perform(get("/api/v1/capabilities/{uuid}", uuid))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(capabilityService).findCapabilityByUuid(uuid);
    }

    @Test
    void getCapabilityByUuid_whenUuidIsMalformed_shouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(get("/api/v1/capabilities/{uuid}", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value("Parameter 'uuid' has an invalid format."));

        verifyNoInteractions(capabilityService);
    }

    @Test
    void getAllCapabilities_whenCapabilitiesExist_shouldReturnList()
            throws Exception {

        UUID firstUuid = UUID.randomUUID();
        UUID secondUuid = UUID.randomUUID();

        List<CapabilityReadOnlyDTO> capabilities = List.of(new CapabilityReadOnlyDTO(
                        firstUuid, "ROLE_CREATE", "Create roles"),
                new CapabilityReadOnlyDTO(
                        secondUuid, "ROLE_READ", "Read roles"));

        when(capabilityService.findAllCapabilities()).thenReturn(capabilities);

        mockMvc.perform(get("/api/v1/capabilities"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].uuid").value(firstUuid.toString()))
                .andExpect(jsonPath("$[0].name").value("ROLE_CREATE"))
                .andExpect(jsonPath("$[0].description").value("Create roles"))
                .andExpect(jsonPath("$[1].uuid").value(secondUuid.toString()))
                .andExpect(jsonPath("$[1].name").value("ROLE_READ"))
                .andExpect(jsonPath("$[1].description").value("Read roles"));

        verify(capabilityService).findAllCapabilities();
    }

    @Test
    void getAllCapabilities_whenNoCapabilitiesExist_shouldReturnEmptyList()
            throws Exception {

        when(capabilityService.findAllCapabilities()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/capabilities"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(0)));

        verify(capabilityService).findAllCapabilities();
    }

    @Test
    void getAllSoftDeletedCapabilities_whenCapabilitiesExist_shouldReturnList()
            throws Exception {

        UUID firstUuid = UUID.randomUUID();
        UUID secondUuid = UUID.randomUUID();

        List<CapabilityReadOnlyDTO> capabilities = List.of(new CapabilityReadOnlyDTO(
                        firstUuid, "ROLE_CREATE", "Create roles"),
                new CapabilityReadOnlyDTO(
                        secondUuid, "ROLE_READ", "Read roles"));

        when(capabilityService.findAllSoftDeletedCapabilities())
                .thenReturn(capabilities);

        mockMvc.perform(get("/api/v1/capabilities/soft-deleted"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].uuid").value(firstUuid.toString()))
                .andExpect(jsonPath("$[0].name").value("ROLE_CREATE"))
                .andExpect(jsonPath("$[0].description").value("Create roles"))
                .andExpect(jsonPath("$[1].uuid").value(secondUuid.toString()))
                .andExpect(jsonPath("$[1].name").value("ROLE_READ"))
                .andExpect(jsonPath("$[1].description").value("Read roles"));

        verify(capabilityService).findAllSoftDeletedCapabilities();
    }

    @Test
    void getAllSoftDeletedCapabilities_whenNoCapabilitiesExist_shouldReturnEmptyList()
            throws Exception {

        when(capabilityService.findAllSoftDeletedCapabilities())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/capabilities/soft-deleted"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(0)));

        verify(capabilityService).findAllSoftDeletedCapabilities();
    }

    @Test
    void updateCapability_whenDataIsValid_shouldReturnUpdatedCapability()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        CapabilityEditDTO dto = new CapabilityEditDTO("Updated description");

        CapabilityReadOnlyDTO updatedCapability = new CapabilityReadOnlyDTO(uuid, "ROLE_CREATE", "Updated description");

        when(capabilityService.updateCapability(uuid, dto))
                .thenReturn(updatedCapability);

        mockMvc.perform(put("/api/v1/capabilities/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "Updated description"}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.uuid").value(uuid.toString()))
                .andExpect(jsonPath("$.name").value("ROLE_CREATE"))
                .andExpect(jsonPath("$.description").value("Updated description"));

        verify(capabilityService).updateCapability(uuid, dto);
    }

    @Test
    void updateCapability_whenDescriptionExceedsMaxLength_shouldReturnBadRequest()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        String description = "a".repeat(256);

        mockMvc.perform(put("/api/v1/capabilities/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "%s"}
                                """.formatted(description)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("CapabilityValidationError"))
                .andExpect(jsonPath("$.message").value("Invalid capability update data"))
                .andExpect(jsonPath("$.errors.description").isNotEmpty());

        verifyNoInteractions(capabilityService);
    }

    @Test
    void updateCapability_whenUuidIsMalformed_shouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(put("/api/v1/capabilities/{uuid}", "not-a-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "Updated description"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value("Parameter 'uuid' has an invalid format."));

        verifyNoInteractions(capabilityService);
    }

    @Test
    void updateCapability_whenJsonIsMalformed_shouldReturnBadRequest()
            throws Exception {

        UUID uuid = UUID.randomUUID();

        mockMvc.perform(put("/api/v1/capabilities/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "Updated description"
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.message").value("Request body is missing or contains invalid JSON."));

        verifyNoInteractions(capabilityService);
    }

    @Test
    void updateCapability_whenRequestBodyIsMissing_shouldReturnBadRequest()
            throws Exception {

        UUID uuid = UUID.randomUUID();

        mockMvc.perform(put("/api/v1/capabilities/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.message").value("Request body is missing or contains invalid JSON."
                ));

        verifyNoInteractions(capabilityService);
    }

    @Test
    void updateCapability_whenCapabilityDoesNotExist_shouldReturnNotFound()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        CapabilityEditDTO dto = new CapabilityEditDTO("Updated description");

        String message = "Capability with UUID " + uuid + " not found";

        EntityNotFoundException exception = new EntityNotFoundException("Capability", message);

        when(capabilityService.updateCapability(uuid, dto))
                .thenThrow(exception);

        mockMvc.perform(put("/api/v1/capabilities/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "Updated description"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(capabilityService).updateCapability(uuid, dto);
    }

    @Test
    void updateCapability_whenServiceRejectsInput_shouldReturnBadRequest()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        CapabilityEditDTO dto = new CapabilityEditDTO("Updated description");

        String message = "Invalid capability update data";

        EntityInvalidArgumentException exception = new EntityInvalidArgumentException("Capability", message);

        when(capabilityService.updateCapability(uuid, dto))
                .thenThrow(exception);

        mockMvc.perform(put("/api/v1/capabilities/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "Updated description"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(capabilityService).updateCapability(uuid, dto);
    }

    @Test
    void deleteCapability_whenCapabilityCanBeDeleted_shouldReturnNoContent()
            throws Exception {

        UUID uuid = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/capabilities/{uuid}", uuid))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(capabilityService).softDeleteCapabilityByUuid(uuid);
    }

    @Test
    void deleteCapability_whenUuidIsMalformed_shouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(delete("/api/v1/capabilities/{uuid}", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value("Parameter 'uuid' has an invalid format."));

        verifyNoInteractions(capabilityService);
    }

    @Test
    void deleteCapability_whenCapabilityDoesNotExist_shouldReturnNotFound()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        String message = "Capability with UUID " + uuid + " not found";

        EntityNotFoundException exception = new EntityNotFoundException("Capability", message);

        doThrow(exception)
                .when(capabilityService)
                .softDeleteCapabilityByUuid(uuid);

        mockMvc.perform(delete("/api/v1/capabilities/{uuid}", uuid))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(capabilityService).softDeleteCapabilityByUuid(uuid);
    }

    @Test
    void deleteCapability_whenAssignedToRole_shouldReturnConflict()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        String message = "Capabilities assigned to roles cannot be deleted.";

        OperationNotAllowedException exception = new OperationNotAllowedException("Capability", message);

        doThrow(exception)
                .when(capabilityService)
                .softDeleteCapabilityByUuid(uuid);

        mockMvc.perform(delete("/api/v1/capabilities/{uuid}", uuid))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(capabilityService).softDeleteCapabilityByUuid(uuid);
    }
}