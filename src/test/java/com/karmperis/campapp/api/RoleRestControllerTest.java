package com.karmperis.campapp.api;

import com.karmperis.campapp.core.ErrorHandler;
import com.karmperis.campapp.core.exceptions.EntityAlreadyExistsException;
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

import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
}