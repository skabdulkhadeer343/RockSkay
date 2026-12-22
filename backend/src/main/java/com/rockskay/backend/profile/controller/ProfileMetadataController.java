package com.rockskay.backend.profile.controller;

import com.rockskay.backend.common.constants.ApiEndpoints;
import com.rockskay.backend.common.dto.ApiResponse;
import com.rockskay.backend.profile.dto.JobRoleResponse;
import com.rockskay.backend.profile.dto.LocationResponse;
import com.rockskay.backend.profile.dto.SkillResponse;
import com.rockskay.backend.profile.service.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiEndpoints.METADATA)
public class ProfileMetadataController {

    private final ProfileService profileService;

    @GetMapping("/skills")
    public ResponseEntity<ApiResponse<List<SkillResponse>>> searchSkills(
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.searchSkills(q),
                "Skills fetched successfully."
        ));
    }

    @GetMapping("/job-roles")
    public ResponseEntity<ApiResponse<List<JobRoleResponse>>> searchJobRoles(
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.searchJobRoles(q),
                "Job roles fetched successfully."
        ));
    }

    @GetMapping("/locations")
    public ResponseEntity<ApiResponse<List<LocationResponse>>> searchLocations(
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.searchLocations(q),
                "Locations fetched successfully."
        ));
    }
}
