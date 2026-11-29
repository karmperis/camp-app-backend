package com.karmperis.campapp.api;

import com.karmperis.campapp.core.exceptions.*;
import com.karmperis.campapp.dto.*;
import com.karmperis.campapp.service.ICapabilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * REST controller for managing capabilities.
 */
@RestController
@RequestMapping("/api/v1/capabilities")
@RequiredArgsConstructor
public class CapabilityRestController {

    private final ICapabilityService capabilityService;

    /**
     * Creates a new capability.
     *
     * @param capabilityInsertDTO the data for the new capability
     * @param bindingResult       the DTO validation results
     * @return a 201 Created response containing the capability DTO and its Location header
     * @throws ValidationException            if DTO validation fails
     * @throws EntityAlreadyExistsException   if the name is already used, including by a soft-deleted capability
     * @throws EntityInvalidArgumentException if service-level validation fails
     */
    @Operation(
            summary = "Create a new capability",
            description = "Creates a new capability in the system."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Capability created successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CapabilityReadOnlyDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body or input data",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    anyOf = {
                                            ValidationErrorResponseDTO.class,
                                            ErrorResponseDTO.class
                                    }
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Capability already exists",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Internal Server Error",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDTO.class)
                    )
            )
    })
    @PostMapping
    public ResponseEntity<CapabilityReadOnlyDTO> createCapability(@Valid @RequestBody CapabilityInsertDTO capabilityInsertDTO, BindingResult bindingResult)
            throws ValidationException, EntityAlreadyExistsException, EntityInvalidArgumentException {

        if (bindingResult.hasErrors()) {
            throw new ValidationException("Capability", "Invalid capability data", bindingResult);
        }

        CapabilityReadOnlyDTO capabilityReadOnlyDTO = capabilityService.saveCapability(capabilityInsertDTO);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequestUri()
                .path("/{uuid}")
                .buildAndExpand(capabilityReadOnlyDTO.uuid())
                .toUri();

        return ResponseEntity
                .created(location)
                .body(capabilityReadOnlyDTO);
    }

    /**
     * Retrieves a non-soft-deleted capability by its UUID.
     *
     * @param uuid the UUID of the capability to retrieve
     * @return a 200 OK response containing the capability DTO
     * @throws EntityNotFoundException        if the capability does not exist or is soft-deleted
     * @throws EntityInvalidArgumentException if the UUID is null
     */
    @Operation(
            summary = "Get capability by UUID",
            description = "Retrieves a non-soft-deleted capability by its UUID."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Capability found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CapabilityReadOnlyDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid UUID format",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Capability not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDTO.class)
                    )
            )
    })
    @GetMapping("/{uuid}")
    public ResponseEntity<CapabilityReadOnlyDTO> getCapabilityByUuid(@PathVariable("uuid") UUID uuid)
            throws EntityNotFoundException, EntityInvalidArgumentException {

        return ResponseEntity.ok(capabilityService.findCapabilityByUuid(uuid));
    }

    /**
     * Returns a list of all non-soft-deleted capabilities sorted by name in ascending order.
     *
     * @return HTTP 200 with a list of capabilities
     */
    @Operation(
            summary = "Get all capabilities",
            description = "Returns a list of all non-soft-deleted capabilities sorted by name in ascending order."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Capabilities retrieved successfully, or an empty list if none are found",
            content = @Content(
                    mediaType = "application/json",
                    array = @ArraySchema(
                            schema = @Schema(implementation = CapabilityReadOnlyDTO.class)
                    )
            )
    )
    @GetMapping
    public ResponseEntity<List<CapabilityReadOnlyDTO>> getAllCapabilities() {
        return ResponseEntity.ok(capabilityService.findAllCapabilities());
    }

    /**
     * Updates the description of a non-soft-deleted capability by its UUID.
     *
     * @param uuid              the UUID of the capability to update
     * @param capabilityEditDTO the DTO containing the updated description
     * @param bindingResult     the result of DTO validation
     * @return HTTP 200 with the updated capability DTO
     * @throws ValidationException            if DTO validation fails
     * @throws EntityNotFoundException        if the capability does not exist or is soft-deleted
     * @throws EntityInvalidArgumentException if service input validation fails
     */
    @Operation(
            summary = "Update an existing capability description",
            description = "Updates the description of a non-soft-deleted capability by its UUID."
                    + "The capability name cannot be changed."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Capability description updated successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CapabilityReadOnlyDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body or input data",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    anyOf = {
                                            ValidationErrorResponseDTO.class,
                                            ErrorResponseDTO.class
                                    }
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Capability does not exist or is soft-deleted",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDTO.class)
                    )
            )
    })
    @PutMapping("/{uuid}")
    public ResponseEntity<CapabilityReadOnlyDTO> updateCapability(@PathVariable("uuid") UUID uuid,
                                                                  @Valid @RequestBody CapabilityEditDTO capabilityEditDTO,
                                                                  BindingResult bindingResult)
            throws ValidationException, EntityNotFoundException, EntityInvalidArgumentException {

        if (bindingResult.hasErrors()) {
            throw new ValidationException("Capability", "Invalid capability update data", bindingResult);
        }

        CapabilityReadOnlyDTO updatedCapabilityDto = capabilityService.updateCapability(uuid, capabilityEditDTO);
        return ResponseEntity.ok(updatedCapabilityDto);
    }

    /**
     * Soft deletes a capability by its UUID.
     *
     * @param uuid the UUID of the capability to soft-delete
     * @return HTTP 204 with no content
     * @throws EntityNotFoundException        if the capability does not exist or is soft-deleted
     * @throws EntityInvalidArgumentException if service input validation fails
     * @throws OperationNotAllowedException   if the capability is assigned to any role, including a soft-deleted role
     */
    @Operation(
            summary = "Soft delete a capability",
            description = "Marks a non-soft-deleted capability as deleted. "
                    + "Capabilities assigned to any role, including a soft-deleted role, cannot be deleted."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Capability successfully soft-deleted",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid UUID format",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Capability does not exist or is already soft-deleted",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Capability is assigned to a role, including a soft-deleted role",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDTO.class)
                    )
            )
    })
    @DeleteMapping("/{uuid}")
    public ResponseEntity<Void> deleteCapability(@PathVariable("uuid") UUID uuid)
            throws EntityNotFoundException, EntityInvalidArgumentException, OperationNotAllowedException {

        capabilityService.softDeleteCapabilityByUuid(uuid);
        return ResponseEntity.noContent().build();
    }

    /**
     * Retrieves all soft-deleted capabilities sorted by name in ascending order.
     *
     * @return HTTP 200 with the capability DTOs, or an empty list if none are found
     */
    @Operation(
            summary = "Get all soft-deleted capabilities",
            description = "Retrieves all soft-deleted capabilities sorted by name in ascending order."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Soft-deleted capabilities retrieved successfully, or an empty list if none are found",
            content = @Content(
                    mediaType = "application/json",
                    array = @ArraySchema(
                            schema = @Schema(implementation = CapabilityReadOnlyDTO.class)
                    )
            )
    )
    @GetMapping("/soft-deleted")
    public ResponseEntity<List<CapabilityReadOnlyDTO>> getAllSoftDeletedCapabilities() {

        return ResponseEntity.ok(capabilityService.findAllSoftDeletedCapabilities());
    }
}