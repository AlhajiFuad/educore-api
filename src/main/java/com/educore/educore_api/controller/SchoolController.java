
package com.educore.educore_api.controller;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.educore.educore_api.dto.ApiErrorResponse;
import com.educore.educore_api.dto.SchoolRegistrationRequest;
import com.educore.educore_api.dto.SchoolResponse;
import com.educore.educore_api.entity.School;
import com.educore.educore_api.service.SchoolService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools")
@Tag(
        name = "School Management",
        description = "Endpoints for registering and managing schools"
)
public class SchoolController {

    private final SchoolService schoolService;

    public SchoolController(SchoolService schoolService) {
        this.schoolService = schoolService;
    }

    // REGISTER SCHOOL
    @PostMapping
    @Operation(
            summary = "Register a school",
            description = "Creates a new school in the EduCore platform."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "School registered successfully",
                    content = @Content(
                            schema = @Schema(implementation = SchoolResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid registration data",
                    content = @Content(
                            schema = @Schema(implementation = ApiErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "A school with this email already exists",
                    content = @Content(
                            schema = @Schema(implementation = ApiErrorResponse.class)
                    )
            )
    })
    public ResponseEntity<SchoolResponse> registerSchool(
            @Valid @RequestBody SchoolRegistrationRequest request) {

        School school = schoolService.registerSchool(
                request.getName(),
                request.getEmail(),
                request.getPhoneNumber(),
                request.getAddress(),
                request.getRegion(),
                request.getTown()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new SchoolResponse(school));
    }

    // GET ALL SCHOOLS
    @GetMapping
    @Operation(
            summary = "Get all schools",
            description = "Returns a paginated list of registered schools."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Schools retrieved successfully"
    )
    public ResponseEntity<Page<SchoolResponse>> getAllSchools(
            @ParameterObject
            @PageableDefault(size = 10, sort = "name")
            Pageable pageable) {

        Page<SchoolResponse> schools = schoolService
                .getAllSchools(pageable)
                .map(SchoolResponse::new);

        return ResponseEntity.ok(schools);
    }

    // GET SCHOOL BY ID
    @GetMapping("/{id}")
    @Operation(
            summary = "Get school by ID",
            description = "Retrieves the details of a specific school."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "School found"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "School not found",
                    content = @Content(
                            schema = @Schema(implementation = ApiErrorResponse.class)
                    )
            )
    })
    public ResponseEntity<SchoolResponse> getSchoolById(
            @PathVariable Long id) {

        School school = schoolService.getSchoolById(id);

        return ResponseEntity.ok(new SchoolResponse(school));
    }

    // UPDATE SCHOOL
    @PutMapping("/{id}")
    @Operation(
            summary = "Update school",
            description = "Updates the information of an existing school."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "School updated successfully"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid school information",
                    content = @Content(
                            schema = @Schema(implementation = ApiErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "School not found",
                    content = @Content(
                            schema = @Schema(implementation = ApiErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Email already belongs to another school",
                    content = @Content(
                            schema = @Schema(implementation = ApiErrorResponse.class)
                    )
            )
    })
    public ResponseEntity<SchoolResponse> updateSchool(
            @PathVariable Long id,
            @Valid @RequestBody SchoolRegistrationRequest request) {

        School school = schoolService.updateSchool(
                id,
                request.getName(),
                request.getEmail(),
                request.getPhoneNumber(),
                request.getAddress(),
                request.getRegion(),
                request.getTown()
        );

        return ResponseEntity.ok(new SchoolResponse(school));
    }

    // DELETE SCHOOL
    @DeleteMapping("/{id}")
    @Operation(
            summary = "Delete school",
            description = "Deletes a registered school by its ID."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "School deleted successfully"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "School not found",
                    content = @Content(
                            schema = @Schema(implementation = ApiErrorResponse.class)
                    )
            )
    })
    public ResponseEntity<Void> deleteSchool(@PathVariable Long id) {

        schoolService.deleteSchool(id);

        return ResponseEntity.noContent().build();
    }

    // SEARCH SCHOOLS
    @GetMapping("/search")
    @Operation(
            summary = "Search schools",
            description = "Searches schools by name or email."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Search completed successfully"
    )
    public ResponseEntity<Page<SchoolResponse>> searchSchools(
            @RequestParam String keyword,
            @ParameterObject
            @PageableDefault(size = 10, sort = "name")
            Pageable pageable) {

        Page<SchoolResponse> schools = schoolService
                .searchSchools(keyword, pageable)
                .map(SchoolResponse::new);

        return ResponseEntity.ok(schools);
    }
}
