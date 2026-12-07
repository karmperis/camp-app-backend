package com.karmperis.campapp.api;

import com.karmperis.campapp.core.ErrorHandler;
import com.karmperis.campapp.core.exceptions.EntityAlreadyExistsException;
import com.karmperis.campapp.core.exceptions.EntityInvalidArgumentException;
import com.karmperis.campapp.core.exceptions.EntityNotFoundException;
import com.karmperis.campapp.core.exceptions.OperationNotAllowedException;
import com.karmperis.campapp.dto.CapabilityReadOnlyDTO;
import com.karmperis.campapp.dto.RoleEditDTO;
import com.karmperis.campapp.dto.RoleInsertDTO;
import com.karmperis.campapp.dto.RoleReadOnlyDTO;
import com.karmperis.campapp.service.IRoleService;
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
 * HTTP-level tests for {@link RoleRestController}.
 */
@WebMvcTest(RoleRestController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ErrorHandler.class)
public class RoleRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IRoleService roleService;

    @Test
    void createRole_whenDataIsValid_shouldReturnCreatedRoleAndLocation() throws Exception {

        UUID uuid = UUID.randomUUID();
        RoleInsertDTO dto = new RoleInsertDTO("CUSTOM_EDITOR");
        RoleReadOnlyDTO savedRole = new RoleReadOnlyDTO(uuid, "CUSTOM_EDITOR");

        when(roleService.saveRole(dto)).thenReturn(savedRole);

        mockMvc.perform(post("/api/v1/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "CUSTOM_EDITOR"}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        HttpHeaders.LOCATION,
                        "http://localhost/api/v1/roles/" + uuid
                ))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.uuid").value(uuid.toString()))
                .andExpect(jsonPath("$.name").value("CUSTOM_EDITOR"));

        verify(roleService).saveRole(dto);
    }

    @Test
    void createRole_whenNameIsBlank_shouldReturnBadRequest() throws Exception {

        mockMvc.perform(post("/api/v1/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""" 
                                {"name": ""}"""))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.code").value("RoleValidationError"))
                .andExpect(jsonPath("$.message").value("Invalid role data"))
                .andExpect(jsonPath("$.errors.name").isNotEmpty());

        verifyNoInteractions(roleService);
    }

    @Test
    void createRole_whenJsonIsMalformed_shouldReturnBadRequest() throws Exception {

        mockMvc.perform(post("/api/v1/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "CUSTOM_EDITOR" """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.message").value(
                        "Request body is missing or contains invalid JSON."
                ));

        verifyNoInteractions(roleService);
    }

    @Test
    void createRole_whenRequestBodyIsMissing_shouldReturnBadRequest() throws Exception {

        mockMvc.perform(post("/api/v1/roles")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.message").value(
                        "Request body is missing or contains invalid JSON."
                ));

        verifyNoInteractions(roleService);
    }

    @Test
    void createRole_whenNameAlreadyExists_shouldReturnConflict() throws Exception {

        RoleInsertDTO dto = new RoleInsertDTO("CUSTOM_EDITOR");

        EntityAlreadyExistsException exception = new EntityAlreadyExistsException("Role", "Role with name CUSTOM_EDITOR already exists");

        when(roleService.saveRole(dto)).thenThrow(exception);

        mockMvc.perform(post("/api/v1/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "CUSTOM_EDITOR"}"""))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(
                        "Role with name CUSTOM_EDITOR already exists"
                ));

        verify(roleService).saveRole(dto);
    }

    @Test
    void getRoleByUuid_whenRoleExists_shouldReturnRole() throws Exception {

        UUID uuid = UUID.randomUUID();
        RoleReadOnlyDTO role = new RoleReadOnlyDTO(uuid, "CUSTOM_EDITOR");

        when(roleService.findRoleByUuid(uuid)).thenReturn(role);

        mockMvc.perform(get("/api/v1/roles/{uuid}", uuid))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.uuid").value(uuid.toString()))
                .andExpect(jsonPath("$.name").value("CUSTOM_EDITOR"));

        verify(roleService).findRoleByUuid(uuid);
    }

    @Test
    void getRoleByUuid_whenRoleDoesNotExist_shouldReturnNotFound()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        String message = "Role with UUID " + uuid + " not found";

        EntityNotFoundException exception = new EntityNotFoundException("Role", message);

        when(roleService.findRoleByUuid(uuid)).thenThrow(exception);

        mockMvc.perform(get("/api/v1/roles/{uuid}", uuid))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).findRoleByUuid(uuid);
    }

    @Test
    void getRoleByUuid_whenUuidIsMalformed_shouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(get("/api/v1/roles/{uuid}", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value("Parameter 'uuid' has an invalid format."));

        verifyNoInteractions(roleService);
    }

    @Test
    void getAllRoles_whenRolesExist_shouldReturnList() throws Exception {

        UUID firstUuid = UUID.randomUUID();
        UUID secondUuid = UUID.randomUUID();

        List<RoleReadOnlyDTO> roles = List.of(new RoleReadOnlyDTO(firstUuid, "CUSTOM_EDITOR"),
                new RoleReadOnlyDTO(secondUuid, "CUSTOM_VIEWER"));

        when(roleService.findAllRoles()).thenReturn(roles);

        mockMvc.perform(get("/api/v1/roles"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].uuid").value(firstUuid.toString()))
                .andExpect(jsonPath("$[0].name").value("CUSTOM_EDITOR"))
                .andExpect(jsonPath("$[1].uuid").value(secondUuid.toString()))
                .andExpect(jsonPath("$[1].name").value("CUSTOM_VIEWER"));

        verify(roleService).findAllRoles();
    }

    @Test
    void getAllRoles_whenNoRolesExist_shouldReturnEmptyList() throws Exception {

        when(roleService.findAllRoles()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/roles"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(0)));

        verify(roleService).findAllRoles();
    }

    @Test
    void getAllSoftDeletedRoles_whenRolesExist_shouldReturnList()
            throws Exception {

        UUID firstUuid = UUID.randomUUID();
        UUID secondUuid = UUID.randomUUID();

        List<RoleReadOnlyDTO> roles = List.of(new RoleReadOnlyDTO(firstUuid, "ARCHIVED_EDITOR"),
                new RoleReadOnlyDTO(secondUuid, "ARCHIVED_VIEWER"));

        when(roleService.findAllSoftDeletedRoles()).thenReturn(roles);

        mockMvc.perform(get("/api/v1/roles/soft-deleted"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].uuid").value(firstUuid.toString()))
                .andExpect(jsonPath("$[0].name").value("ARCHIVED_EDITOR"))
                .andExpect(jsonPath("$[1].uuid").value(secondUuid.toString()))
                .andExpect(jsonPath("$[1].name").value("ARCHIVED_VIEWER"));

        verify(roleService).findAllSoftDeletedRoles();
    }

    @Test
    void getAllSoftDeletedRoles_whenNoRolesExist_shouldReturnEmptyList()
            throws Exception {

        when(roleService.findAllSoftDeletedRoles()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/roles/soft-deleted"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(0)));

        verify(roleService).findAllSoftDeletedRoles();
    }

    @Test
    void updateRole_whenDataIsValid_shouldReturnUpdatedRole() throws Exception {

        UUID uuid = UUID.randomUUID();
        RoleEditDTO dto = new RoleEditDTO("UPDATED_EDITOR");
        RoleReadOnlyDTO updatedRole = new RoleReadOnlyDTO(uuid, "UPDATED_EDITOR");

        when(roleService.updateRole(uuid, dto)).thenReturn(updatedRole);

        mockMvc.perform(put("/api/v1/roles/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "UPDATED_EDITOR"}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.uuid").value(uuid.toString()))
                .andExpect(jsonPath("$.name").value("UPDATED_EDITOR"));

        verify(roleService).updateRole(uuid, dto);
    }

    @Test
    void updateRole_whenNameIsBlank_shouldReturnBadRequest() throws Exception {

        UUID uuid = UUID.randomUUID();

        mockMvc.perform(put("/api/v1/roles/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("RoleValidationError"))
                .andExpect(jsonPath("$.message").value("Invalid role update data"))
                .andExpect(jsonPath("$.errors.name").isNotEmpty());

        verifyNoInteractions(roleService);
    }

    @Test
    void updateRole_whenUuidIsMalformed_shouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(put("/api/v1/roles/{uuid}", "not-a-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "UPDATED_EDITOR"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value("Parameter 'uuid' has an invalid format."));

        verifyNoInteractions(roleService);
    }

    @Test
    void updateRole_whenJsonIsMalformed_shouldReturnBadRequest()
            throws Exception {

        UUID uuid = UUID.randomUUID();

        mockMvc.perform(put("/api/v1/roles/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "UPDATED_EDITOR"
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.message").value("Request body is missing or contains invalid JSON."));

        verifyNoInteractions(roleService);
    }

    @Test
    void updateRole_whenRequestBodyIsMissing_shouldReturnBadRequest()
            throws Exception {

        UUID uuid = UUID.randomUUID();

        mockMvc.perform(put("/api/v1/roles/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.message").value("Request body is missing or contains invalid JSON."));

        verifyNoInteractions(roleService);
    }

    @Test
    void updateRole_whenRoleDoesNotExist_shouldReturnNotFound()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        RoleEditDTO dto = new RoleEditDTO("UPDATED_EDITOR");
        String message = "Role with UUID " + uuid + " not found";

        EntityNotFoundException exception = new EntityNotFoundException("Role", message);

        when(roleService.updateRole(uuid, dto)).thenThrow(exception);

        mockMvc.perform(put("/api/v1/roles/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "UPDATED_EDITOR"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).updateRole(uuid, dto);
    }

    @Test
    void updateRole_whenNameAlreadyExists_shouldReturnConflict()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        RoleEditDTO dto = new RoleEditDTO("UPDATED_EDITOR");
        String message = "Role with name UPDATED_EDITOR already exists";

        EntityAlreadyExistsException exception = new EntityAlreadyExistsException("Role", message);

        when(roleService.updateRole(uuid, dto)).thenThrow(exception);

        mockMvc.perform(put("/api/v1/roles/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "UPDATED_EDITOR"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).updateRole(uuid, dto);
    }

    @Test
    void updateRole_whenOperationIsNotAllowed_shouldReturnConflict()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        RoleEditDTO dto = new RoleEditDTO("UPDATED_EDITOR");
        String message = "Built-in roles cannot be renamed.";

        OperationNotAllowedException exception = new OperationNotAllowedException("Role", message);

        when(roleService.updateRole(uuid, dto)).thenThrow(exception);

        mockMvc.perform(put("/api/v1/roles/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "UPDATED_EDITOR"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).updateRole(uuid, dto);
    }

    @Test
    void updateRole_whenServiceRejectsInput_shouldReturnBadRequest()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        RoleEditDTO dto = new RoleEditDTO("UPDATED_EDITOR");
        String message = "Invalid role update data";

        EntityInvalidArgumentException exception = new EntityInvalidArgumentException("Role", message);

        when(roleService.updateRole(uuid, dto)).thenThrow(exception);

        mockMvc.perform(put("/api/v1/roles/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "UPDATED_EDITOR"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).updateRole(uuid, dto);
    }

    @Test
    void deleteRole_whenRoleCanBeDeleted_shouldReturnNoContent()
            throws Exception {

        UUID uuid = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/roles/{uuid}", uuid))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(roleService).softDeleteRoleByUuid(uuid);
    }

    @Test
    void deleteRole_whenUuidIsMalformed_shouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(delete("/api/v1/roles/{uuid}", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value(
                        "Parameter 'uuid' has an invalid format."));

        verifyNoInteractions(roleService);
    }

    @Test
    void deleteRole_whenRoleDoesNotExist_shouldReturnNotFound()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        String message = "Role with UUID " + uuid + " not found";

        EntityNotFoundException exception = new EntityNotFoundException("Role", message);

        doThrow(exception)
                .when(roleService)
                .softDeleteRoleByUuid(uuid);

        mockMvc.perform(delete("/api/v1/roles/{uuid}", uuid))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).softDeleteRoleByUuid(uuid);
    }

    @Test
    void deleteRole_whenOperationIsNotAllowed_shouldReturnConflict()
            throws Exception {

        UUID uuid = UUID.randomUUID();
        String message = "Built-in roles cannot be deleted.";

        OperationNotAllowedException exception = new OperationNotAllowedException("Role", message);

        doThrow(exception)
                .when(roleService)
                .softDeleteRoleByUuid(uuid);

        mockMvc.perform(delete("/api/v1/roles/{uuid}", uuid))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).softDeleteRoleByUuid(uuid);
    }

    @Test
    void getRoleCapabilities_whenCapabilitiesExist_shouldReturnList()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();
        UUID firstUuid = UUID.randomUUID();
        UUID secondUuid = UUID.randomUUID();

        List<CapabilityReadOnlyDTO> capabilities = List.of(new CapabilityReadOnlyDTO(
                        firstUuid, "ROLE_CREATE", "Create roles"),
                new CapabilityReadOnlyDTO(
                        secondUuid, "ROLE_READ", "Read roles")
        );

        when(roleService.findCapabilitiesByRoleUuid(roleUuid))
                .thenReturn(capabilities);

        mockMvc.perform(get("/api/v1/roles/{roleUuid}/capabilities", roleUuid))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].uuid").value(firstUuid.toString()))
                .andExpect(jsonPath("$[0].name").value("ROLE_CREATE"))
                .andExpect(jsonPath("$[0].description").value("Create roles"))
                .andExpect(jsonPath("$[1].uuid").value(secondUuid.toString()))
                .andExpect(jsonPath("$[1].name").value("ROLE_READ"))
                .andExpect(jsonPath("$[1].description").value("Read roles"));

        verify(roleService).findCapabilitiesByRoleUuid(roleUuid);
    }

    @Test
    void getRoleCapabilities_whenNoCapabilitiesExist_shouldReturnEmptyList()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();

        when(roleService.findCapabilitiesByRoleUuid(roleUuid))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/roles/{roleUuid}/capabilities", roleUuid))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(0)));

        verify(roleService).findCapabilitiesByRoleUuid(roleUuid);
    }

    @Test
    void getRoleCapabilities_whenRoleDoesNotExist_shouldReturnNotFound()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();
        String message = "Role with UUID " + roleUuid + " not found";

        EntityNotFoundException exception = new EntityNotFoundException("Role", message);

        when(roleService.findCapabilitiesByRoleUuid(roleUuid))
                .thenThrow(exception);

        mockMvc.perform(get("/api/v1/roles/{roleUuid}/capabilities", roleUuid))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).findCapabilitiesByRoleUuid(roleUuid);
    }

    @Test
    void getRoleCapabilities_whenRoleUuidIsMalformed_shouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(get(
                        "/api/v1/roles/{roleUuid}/capabilities", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value(
                        "Parameter 'roleUuid' has an invalid format."));

        verifyNoInteractions(roleService);
    }

    @Test
    void assignCapability_whenAssignmentSucceeds_shouldReturnNoContent()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();
        UUID capabilityUuid = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/roles/{roleUuid}/capabilities/{capabilityUuid}",
                        roleUuid, capabilityUuid))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(roleService).assignCapabilityToRole(roleUuid, capabilityUuid);
    }

    @Test
    void assignCapability_whenRoleUuidIsMalformed_shouldReturnBadRequest()
            throws Exception {

        UUID capabilityUuid = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/roles/{roleUuid}/capabilities/{capabilityUuid}",
                        "not-a-uuid", capabilityUuid))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value("Parameter 'roleUuid' has an invalid format."));

        verifyNoInteractions(roleService);
    }

    @Test
    void assignCapability_whenCapabilityUuidIsMalformed_shouldReturnBadRequest()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/roles/{roleUuid}/capabilities/{capabilityUuid}",
                        roleUuid, "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value("Parameter 'capabilityUuid' has an invalid format."));

        verifyNoInteractions(roleService);
    }

    @Test
    void assignCapability_whenRoleDoesNotExist_shouldReturnNotFound()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();
        UUID capabilityUuid = UUID.randomUUID();
        String message = "Role with UUID " + roleUuid + " not found";

        EntityNotFoundException exception = new EntityNotFoundException("Role", message);

        doThrow(exception)
                .when(roleService)
                .assignCapabilityToRole(roleUuid, capabilityUuid);

        mockMvc.perform(post("/api/v1/roles/{roleUuid}/capabilities/{capabilityUuid}",
                        roleUuid, capabilityUuid))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).assignCapabilityToRole(roleUuid, capabilityUuid);
    }

    @Test
    void assignCapability_whenCapabilityDoesNotExist_shouldReturnNotFound()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();
        UUID capabilityUuid = UUID.randomUUID();
        String message = "Capability with UUID " + capabilityUuid + " not found";

        EntityNotFoundException exception = new EntityNotFoundException("Capability", message);

        doThrow(exception)
                .when(roleService)
                .assignCapabilityToRole(roleUuid, capabilityUuid);

        mockMvc.perform(post(
                        "/api/v1/roles/{roleUuid}/capabilities/{capabilityUuid}",
                        roleUuid, capabilityUuid
                ))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).assignCapabilityToRole(roleUuid, capabilityUuid);
    }

    @Test
    void assignCapability_whenAlreadyAssigned_shouldReturnConflict()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();
        UUID capabilityUuid = UUID.randomUUID();
        String message = "Capability with UUID " + capabilityUuid
                + " is already assigned to role with UUID " + roleUuid;

        EntityAlreadyExistsException exception = new EntityAlreadyExistsException("Capability", message);

        doThrow(exception)
                .when(roleService)
                .assignCapabilityToRole(roleUuid, capabilityUuid);

        mockMvc.perform(post("/api/v1/roles/{roleUuid}/capabilities/{capabilityUuid}", roleUuid, capabilityUuid))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).assignCapabilityToRole(roleUuid, capabilityUuid);
    }

    @Test
    void removeCapability_whenRemovalSucceeds_shouldReturnNoContent()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();
        UUID capabilityUuid = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/roles/{roleUuid}/capabilities/{capabilityUuid}",
                        roleUuid, capabilityUuid))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(roleService).removeCapabilityFromRole(roleUuid, capabilityUuid);
    }

    @Test
    void removeCapability_whenRoleUuidIsMalformed_shouldReturnBadRequest()
            throws Exception {

        UUID capabilityUuid = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/roles/{roleUuid}/capabilities/{capabilityUuid}",
                        "not-a-uuid", capabilityUuid))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value(
                        "Parameter 'roleUuid' has an invalid format."));

        verifyNoInteractions(roleService);
    }

    @Test
    void removeCapability_whenCapabilityUuidIsMalformed_shouldReturnBadRequest()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/roles/{roleUuid}/capabilities/{capabilityUuid}",
                        roleUuid, "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value(
                        "Parameter 'capabilityUuid' has an invalid format."));

        verifyNoInteractions(roleService);
    }

    @Test
    void removeCapability_whenRoleDoesNotExist_shouldReturnNotFound()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();
        UUID capabilityUuid = UUID.randomUUID();
        String message = "Role with UUID " + roleUuid + " not found";

        EntityNotFoundException exception = new EntityNotFoundException("Role", message);

        doThrow(exception)
                .when(roleService)
                .removeCapabilityFromRole(roleUuid, capabilityUuid);

        mockMvc.perform(delete("/api/v1/roles/{roleUuid}/capabilities/{capabilityUuid}",
                        roleUuid, capabilityUuid))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).removeCapabilityFromRole(roleUuid, capabilityUuid);
    }

    @Test
    void removeCapability_whenCapabilityDoesNotExist_shouldReturnNotFound()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();
        UUID capabilityUuid = UUID.randomUUID();
        String message = "Capability with UUID " + capabilityUuid + " not found";

        EntityNotFoundException exception = new EntityNotFoundException("Capability", message);

        doThrow(exception)
                .when(roleService)
                .removeCapabilityFromRole(roleUuid, capabilityUuid);

        mockMvc.perform(delete("/api/v1/roles/{roleUuid}/capabilities/{capabilityUuid}",
                        roleUuid, capabilityUuid))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).removeCapabilityFromRole(roleUuid, capabilityUuid);
    }

    @Test
    void removeCapability_whenNotAssigned_shouldReturnBadRequest()
            throws Exception {

        UUID roleUuid = UUID.randomUUID();
        UUID capabilityUuid = UUID.randomUUID();
        String message = "Capability with UUID " + capabilityUuid
                + " is not assigned to role with UUID " + roleUuid;

        EntityInvalidArgumentException exception = new EntityInvalidArgumentException("Capability", message);

        doThrow(exception)
                .when(roleService)
                .removeCapabilityFromRole(roleUuid, capabilityUuid);

        mockMvc.perform(delete("/api/v1/roles/{roleUuid}/capabilities/{capabilityUuid}",
                        roleUuid, capabilityUuid))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(exception.getCode()))
                .andExpect(jsonPath("$.message").value(message));

        verify(roleService).removeCapabilityFromRole(roleUuid, capabilityUuid);
    }
}