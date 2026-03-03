package com.NirajCS.MoneyManager.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.NirajCS.MoneyManager.entity.ProfileEntity;
import com.NirajCS.MoneyManager.services.CategoryInitializationService;
import com.NirajCS.MoneyManager.services.ProfileServices;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final CategoryInitializationService categoryInitializationService;
    private final ProfileServices profileServices;

    /**
     * Manual endpoint to initialize predefined categories for the current user
     * Useful for existing users who registered before the auto-initialization
     * feature
     */
    @PostMapping("/initialize-categories")
    public ResponseEntity<String> initializeCategoriesForCurrentUser() {
        ProfileEntity profile = profileServices.getCurrentProfile();

        // Check if categories already exist
        if (categoryInitializationService.hasPredefinedCategories(profile.getId())) {
            return ResponseEntity.ok("Predefined categories already exist for this profile");
        }

        // Initialize categories
        categoryInitializationService.initializePredefinedCategories(profile);

        return ResponseEntity.ok("Successfully initialized 61 predefined categories");
    }
}
