package com.NirajCS.MoneyManager.services;

import java.util.Map;
import java.util.UUID;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.NirajCS.MoneyManager.dto.AuthDTO;
import com.NirajCS.MoneyManager.dto.ProfileDTO;
import com.NirajCS.MoneyManager.dto.ProfileResponseDTO;
import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.repository.ProfileRepository;
import com.NirajCS.MoneyManager.util.JwtUtil;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProfileServices {

    private final ProfileRepository profileRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final CategoryInitializationService categoryInitializationService;

    public ProfileResponseDTO registerProfile(ProfileDTO profileDTO) {
        ProfileEntity newProfile = toEntity(profileDTO);
        newProfile.setActivationToken(UUID.randomUUID().toString());
        newProfile = profileRepository.save(newProfile);
        // send activation email (non-blocking - don't fail signup if email fails)
        try {
            String activationLink = "http://localhost:8080/api/v1.0/activate?token="
                    + newProfile.getActivationToken();
            String subject = "Activate your MoneyManager account";
            String body = "Dear " + newProfile.getFullname() + ",\n\n"
                    + "Please click the following link to activate your account:\n"
                    + activationLink + "\n\n"
                    + "Thank you,\nMoneyManager Team";
            boolean emailSent = emailService.sendEmail(newProfile.getEmail(), subject, body);
            if (!emailSent) {
                System.out.println("Email notification failed, but account created successfully");
            }
        } catch (Exception e) {
            System.err.println("Error sending activation email: " + e.getMessage());
            // Don't fail signup if email has issues
        }
        return toResponseDTO(newProfile);
    }

    private ProfileEntity toEntity(ProfileDTO profileDTO) {
        ProfileEntity profileEntity = ProfileEntity.builder()
                .id(profileDTO.getId())
                .fullname(profileDTO.getFullname())
                .email(profileDTO.getEmail())
                .password(passwordEncoder.encode(profileDTO.getPassword()))
                .ProflieImageUrl(profileDTO.getProflieImageUrl())
                .createdAt(profileDTO.getCreatedAt())
                .updatedAt(profileDTO.getUpdatedAt())
                .build();
        return profileEntity;
    }

    private ProfileResponseDTO toResponseDTO(ProfileEntity profileEntity) {
        return ProfileResponseDTO.builder()
                .id(profileEntity.getId())
                .fullname(profileEntity.getFullname())
                .email(profileEntity.getEmail())
                .ProflieImageUrl(profileEntity.getProflieImageUrl())
                .createdAt(profileEntity.getCreatedAt())
                .updatedAt(profileEntity.getUpdatedAt())
                .isActive(profileEntity.getIsActive())
                .build();
    }

    public ProfileDTO toDTO(ProfileEntity profileEntity) {
        return ProfileDTO.builder()
                .id(profileEntity.getId())
                .fullname(profileEntity.getFullname())
                .email(profileEntity.getEmail())
                .ProflieImageUrl(profileEntity.getProflieImageUrl())
                .createdAt(profileEntity.getCreatedAt())
                .updatedAt(profileEntity.getUpdatedAt())
                .isActive(profileEntity.getIsActive())
                .build();
    }

    public boolean activateProfile(String activationToken) {
        return profileRepository.findByActivationToken(activationToken)
                .map(profile -> {
                    profile.setIsActive(true);
                    profileRepository.save(profile);

                    // Initialize predefined categories for new user
                    if (!categoryInitializationService.hasPredefinedCategories(profile.getId())) {
                        categoryInitializationService.initializePredefinedCategories(profile);
                    }

                    return true;
                }).orElse(false);
    }

    public boolean isAccountActive(String email) {
        return profileRepository.findByEmail(email)
                .map(ProfileEntity::getIsActive)
                .orElse(false);
    }

    public ProfileEntity getCurrentProfile() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return profileRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Profile not found with email : " + authentication.getName()));
    }

    public ProfileDTO getPublicProfile(String email) {
        ProfileEntity currentUser = null;
        if (email == null) {
            currentUser = getCurrentProfile();
        } else {
            currentUser = profileRepository.findByEmail(email)
                    .orElseThrow(() -> new UsernameNotFoundException("Profile not found with email : " + email));
        }
        return ProfileDTO.builder()
                .id(currentUser.getId())
                .fullname(currentUser.getFullname())
                .email(currentUser.getEmail())
                .ProflieImageUrl(currentUser.getProflieImageUrl())
                .createdAt(currentUser.getCreatedAt())
                .updatedAt(currentUser.getUpdatedAt())
                .build();

    }

    public ProfileEntity findById(Long profileId) {
        return profileRepository.findById(profileId)
                .orElseThrow(() -> new UsernameNotFoundException("Profile not found with id : " + profileId));
    }

    public ProfileEntity getProfileById(Long profileId) {
        return findById(profileId);
    }

    public Map<String, Object> authenticateAndGenerateToken(AuthDTO authDTO) {
        try {
            authenticationManager
                    .authenticate(new UsernamePasswordAuthenticationToken(authDTO.getEmail(), authDTO.getPassword()));
            // final UserDetails userDetails =
            // appUserDetailServices.loadUserByUsername(authDTO.getEmail());
            String token = jwtUtil.generateToken(authDTO.getEmail());
            return Map.of(
                    "token", token,
                    "user", getPublicProfile(authDTO.getEmail()));
        } catch (Exception e) {
            throw new RuntimeException("Invalid Login Credentials");

        }
    }
}
