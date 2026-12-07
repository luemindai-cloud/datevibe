package com.aivideochat.controller;

import com.aivideochat.entity.AiProfile;
import com.aivideochat.repository.AiProfileRepository;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Controller
public class AiProfileController {

    private final AiProfileRepository aiProfileRepository;

    // Upload folders
    private final Path imageUploadPath;
    private final Path videoUploadPath;

    public AiProfileController(AiProfileRepository aiProfileRepository) {
        this.aiProfileRepository = aiProfileRepository;
        String projectRoot = System.getProperty("user.dir");
        this.imageUploadPath = Paths.get(projectRoot, "deedi-uploads", "images").toAbsolutePath().normalize();
        this.videoUploadPath = Paths.get(projectRoot, "deedi-uploads", "videos").toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.imageUploadPath);
            Files.createDirectories(this.videoUploadPath);
        } catch (IOException e) {
            System.err.println("Could not create upload dirs: " + e.getMessage());
        }
    }

    // =====================================================
    // USER PROFILE PAGE
    // =====================================================
    @GetMapping("/profile/{id}")
    public String showProfile(
            @PathVariable("id") Long id,
            Model model) {

        AiProfile profile = aiProfileRepository.findById(id).orElse(null);
        if (profile == null) {
            return "redirect:/";
        }

        model.addAttribute("profile", profile);
        return "profile";
    }

    // =====================================================
    // ADMIN - VIEW AI PROFILES
    // =====================================================
    @GetMapping("/admin/profiles")
    public String adminProfiles(
            HttpSession session,
            Model model) {

        if (!isAdmin(session)) {
            return "redirect:/admin/login";
        }

        model.addAttribute(
                "profiles",
                aiProfileRepository.findAll()
        );

        return "admin/profiles";
    }

    // =====================================================
    // ADMIN - ADD PROFILE PAGE
    // =====================================================
    @GetMapping("/admin/profiles/add")
    public String showAddProfilePage(HttpSession session) {

        if (!isAdmin(session)) {
            return "redirect:/admin/login";
        }

        return "admin/add-profile";
    }

    // =====================================================
    // ADMIN - ADD PROFILE WITH IMAGE + VIDEO
    // =====================================================
    @PostMapping("/admin/profiles/add")
    public String addProfile(
    		@RequestParam("name") String name,
    		@RequestParam("age") int age,
    		@RequestParam("description") String description,
    		@RequestParam("personality") String personality,
            @RequestParam("profileImage") MultipartFile profileImage,
            @RequestParam("videoFile") MultipartFile videoFile,
            @RequestParam(value = "online", defaultValue = "false") boolean online,
            HttpSession session,
            Model model) {

        if (!isAdmin(session)) {
            return "redirect:/admin/login";
        }

        if (profileImage == null || profileImage.isEmpty()) {
            model.addAttribute("error", "Please select a profile image.");
            return "admin/add-profile";
        }

        if (videoFile == null || videoFile.isEmpty()) {
            model.addAttribute("error", "Please select a video.");
            return "admin/add-profile";
        }

        try {
            Files.createDirectories(imageUploadPath);
            Files.createDirectories(videoUploadPath);

            // IMAGE
            String imageExtension = getExtension(profileImage.getOriginalFilename());
            String imageFileName = UUID.randomUUID() + imageExtension;
            Path imagePath = imageUploadPath.resolve(imageFileName);

            Files.copy(
                    profileImage.getInputStream(),
                    imagePath,
                    StandardCopyOption.REPLACE_EXISTING
            );

            // VIDEO
            String videoExtension = getExtension(videoFile.getOriginalFilename());
            String videoFileName = UUID.randomUUID() + videoExtension;
            Path videoPath = videoUploadPath.resolve(videoFileName);

            Files.copy(
                    videoFile.getInputStream(),
                    videoPath,
                    StandardCopyOption.REPLACE_EXISTING
            );

            // SAVE PROFILE
            AiProfile profile = new AiProfile(
                    name,
                    age,
                    description,
                    personality,
                    imageFileName,
                    online
            );

            profile.setVideoFile(videoFileName);
            aiProfileRepository.save(profile);

            return "redirect:/admin/profiles";

        } catch (IOException e) {
            e.printStackTrace();
            model.addAttribute("error", "File upload failed. Please try again.");
            return "admin/add-profile";
        }
    }

    // =====================================================
    // ADMIN - EDIT PROFILE PAGE
    // =====================================================
    @GetMapping("/admin/profiles/edit/{id}")
    public String showEditProfilePage(
            @PathVariable("id") Long id,
            HttpSession session,
            Model model) {

        if (!isAdmin(session)) {
            return "redirect:/admin/login";
        }

        AiProfile profile = aiProfileRepository.findById(id).orElse(null);
        if (profile == null) {
            return "redirect:/admin/profiles";
        }

        model.addAttribute("profile", profile);
        return "admin/edit-profile";
    }

    // =====================================================
    // ADMIN - UPDATE PROFILE WITH IMAGE + VIDEO
    // =====================================================
    @PostMapping("/admin/profiles/edit/{id}")
    public String editProfile(
            @PathVariable("id") Long id,
            @RequestParam("name") String name,
            @RequestParam("age") int age,
            @RequestParam("description") String description,
            @RequestParam("personality") String personality,
            @RequestParam(value = "profileImage", required = false) MultipartFile profileImage,
            @RequestParam(value = "videoFile", required = false) MultipartFile videoFile,
            @RequestParam(value = "online", defaultValue = "false") boolean online,
            HttpSession session,
            Model model) {

        if (!isAdmin(session)) {
            return "redirect:/admin/login";
        }

        AiProfile profile = aiProfileRepository.findById(id).orElse(null);
        if (profile == null) {
            return "redirect:/admin/profiles";
        }

        try {
            Files.createDirectories(imageUploadPath);
            Files.createDirectories(videoUploadPath);

            // Update basic info
            profile.setName(name);
            profile.setAge(age);
            profile.setDescription(description);
            profile.setPersonality(personality);
            profile.setOnline(online);

            // Update image if provided
            if (profileImage != null && !profileImage.isEmpty()) {
                String imageExtension = getExtension(profileImage.getOriginalFilename());
                String imageFileName = UUID.randomUUID() + imageExtension;
                Path imagePath = imageUploadPath.resolve(imageFileName);

                Files.copy(
                        profileImage.getInputStream(),
                        imagePath,
                        StandardCopyOption.REPLACE_EXISTING
                );

                profile.setProfileImage(imageFileName);
            }

            // Update video if provided
            if (videoFile != null && !videoFile.isEmpty()) {
                String videoExtension = getExtension(videoFile.getOriginalFilename());
                String videoFileName = UUID.randomUUID() + videoExtension;
                Path videoPath = videoUploadPath.resolve(videoFileName);

                Files.copy(
                        videoFile.getInputStream(),
                        videoPath,
                        StandardCopyOption.REPLACE_EXISTING
                );

                profile.setVideoFile(videoFileName);
            }

            // Save updated profile
            aiProfileRepository.save(profile);

            return "redirect:/admin/profiles";

        } catch (IOException e) {
            e.printStackTrace();
            model.addAttribute("error", "File upload failed. Please try again.");
            model.addAttribute("profile", profile);
            return "admin/edit-profile";
        }
    }

    // =====================================================
    // ADMIN - DELETE AI PROFILE
    // =====================================================
    @PostMapping("/admin/profiles/delete/{id}")
    public String deleteProfile(
            @PathVariable("id") Long id,
            HttpSession session) {

        if (!isAdmin(session)) {
            return "redirect:/admin/login";
        }

        if (aiProfileRepository.existsById(id)) {
            aiProfileRepository.deleteById(id);
        }

        return "redirect:/admin/profiles";
    }

    private String getExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".")).toLowerCase();
    }

    private boolean isAdmin(HttpSession session) {
        Boolean adminLoggedIn = (Boolean) session.getAttribute("adminLoggedIn");
        return adminLoggedIn != null && adminLoggedIn;
    }
}
