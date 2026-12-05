package com.vms.backend.modules.assignments.controller;

import com.vms.backend.common.response.ApiResponse;
import com.vms.backend.modules.assignments.dto.AssignmentRequest;
import com.vms.backend.modules.assignments.dto.AssignmentResponse;
import com.vms.backend.modules.assignments.service.AssignmentService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/assignments")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    // POST: Create a new driver-vehicle assignment.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AssignmentResponse> createAssignment(
            @Valid @RequestBody AssignmentRequest request) {

        AssignmentResponse assignment =
                assignmentService.createAssignment(request);

        return ApiResponse.success(
                "Driver assigned to vehicle successfully.",
                assignment);
    }

    // GET: Retrieve all assignments, including released ones.
    @GetMapping
    public ApiResponse<List<AssignmentResponse>> getAllAssignments() {

        List<AssignmentResponse> assignments =
                assignmentService.getAllAssignments();

        return ApiResponse.success(
                "Assignment history retrieved successfully.",
                assignments);
    }

    // GET: Retrieve only active assignments.
    @GetMapping("/active")
    public ApiResponse<List<AssignmentResponse>> getActiveAssignments() {

        List<AssignmentResponse> assignments =
                assignmentService.getActiveAssignments();

        return ApiResponse.success(
                "Active assignments retrieved successfully.",
                assignments);
    }

    // GET: Retrieve an assignment by ID.
    @GetMapping("/{id}")
    public ApiResponse<AssignmentResponse> getAssignmentById(
            @PathVariable Long id) {

        AssignmentResponse assignment =
                assignmentService.getAssignmentById(id);

        return ApiResponse.success(
                "Assignment retrieved successfully.",
                assignment);
    }

    // POST: Release an active assignment.
    @PostMapping("/{id}/release")
    public ApiResponse<AssignmentResponse> releaseAssignment(
            @PathVariable Long id) {

        AssignmentResponse assignment =
                assignmentService.releaseAssignment(id);

        return ApiResponse.success(
                "Vehicle assignment released successfully.",
                assignment);
    }
}