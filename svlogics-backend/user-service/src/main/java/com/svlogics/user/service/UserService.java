package com.svlogics.user.service;

import com.svlogics.user.domain.InstructorProfile;
import com.svlogics.user.domain.Profile;
import com.svlogics.user.dto.*;
import com.svlogics.user.repository.InstructorProfileRepository;
import com.svlogics.user.repository.ProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class UserService {

    private final ProfileRepository profileRepository;
    private final InstructorProfileRepository instructorProfileRepository;

    public UserService(ProfileRepository profileRepository,
                       InstructorProfileRepository instructorProfileRepository) {
        this.profileRepository = profileRepository;
        this.instructorProfileRepository = instructorProfileRepository;
    }

    /**
     * Get-or-create profile for a user. Profile is auto-created on first access
     * (since auth-service registers users but doesn't create profiles).
     */
    @Transactional(readOnly = true)
    public ProfileResponse getProfile(UUID userId) {
        Profile profile = profileRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Profile not found for user: " + userId));
        return toProfileResponse(profile);
    }

    public ProfileResponse upsertProfile(UUID userId, UpdateProfileRequest request) {
        Profile profile = profileRepository.findById(userId)
                .orElse(Profile.builder().userId(userId).name("").build());

        if (request.name() != null) profile.setName(request.name());
        if (request.bio() != null) profile.setBio(request.bio());
        if (request.avatarUrl() != null) profile.setAvatarUrl(request.avatarUrl());
        if (request.phone() != null) profile.setPhone(request.phone());

        return toProfileResponse(profileRepository.save(profile));
    }

    /**
     * Create a minimal profile — called internally when a user registers.
     * The name comes from the signup request.
     */
    public ProfileResponse createProfile(UUID userId, String name) {
        Profile profile = Profile.builder()
                .userId(userId)
                .name(name)
                .build();
        return toProfileResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public InstructorProfileResponse getInstructorProfile(UUID userId) {
        Profile profile = profileRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Profile not found"));
        InstructorProfile ip = instructorProfileRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Instructor profile not found"));
        return toInstructorProfileResponse(profile, ip);
    }

    public InstructorProfileResponse upsertInstructorProfile(UUID userId, UpdateInstructorProfileRequest request) {
        Profile profile = profileRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Profile not found. Create a student profile first."));

        InstructorProfile ip = instructorProfileRepository.findById(userId)
                .orElse(InstructorProfile.builder().userId(userId).build());

        if (request.headline() != null) ip.setHeadline(request.headline());
        if (request.expertise() != null) ip.setExpertise(request.expertise());

        return toInstructorProfileResponse(profile, instructorProfileRepository.save(ip));
    }

    private ProfileResponse toProfileResponse(Profile p) {
        return new ProfileResponse(p.getUserId(), p.getName(), p.getBio(),
                p.getAvatarUrl(), p.getPhone(), p.getCreatedAt());
    }

    private InstructorProfileResponse toInstructorProfileResponse(Profile p, InstructorProfile ip) {
        return new InstructorProfileResponse(p.getUserId(), p.getName(), p.getBio(),
                p.getAvatarUrl(), ip.getHeadline(), ip.getExpertise(), p.getCreatedAt());
    }
}
