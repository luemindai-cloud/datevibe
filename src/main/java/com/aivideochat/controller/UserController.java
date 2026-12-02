
package com.aivideochat.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.aivideochat.entity.User;
import com.aivideochat.repository.UserRepository;
import com.aivideochat.repository.AiProfileRepository;

import jakarta.servlet.http.HttpSession;

import java.util.Map;

import java.time.LocalDateTime;

import com.aivideochat.entity.AiProfile;
import com.aivideochat.entity.ChatMessage;
import com.aivideochat.repository.ChatMessageRepository;
import com.aivideochat.service.ChatReplyService;
import java.util.List;

import java.util.ArrayList;
import java.util.HashMap;

@Controller
public class UserController {

    private final UserRepository userRepository;
    private final AiProfileRepository aiProfileRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ChatReplyService chatReplyService;

    public UserController(
            UserRepository userRepository,
            AiProfileRepository aiProfileRepository,
            ChatMessageRepository chatMessageRepository,
            ChatReplyService chatReplyService) {

        this.userRepository = userRepository;
        this.aiProfileRepository = aiProfileRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.chatReplyService = chatReplyService;
    }
    
    @GetMapping("/")
    public String showWelcomePage() {
        return "index";
    }

    @GetMapping("/quick-login")
    public String showQuickLoginPage() {
        return "quick-login";
    }

    @PostMapping("/quick-login")
    public String quickLogin(
            @RequestParam("name") String name,
            @RequestParam("age") int age,
            Model model,
            HttpSession session) {

        // Prevent duplicate welcome messages in the same session
        Long existingUserId = (Long) session.getAttribute("userId");

        if (existingUserId != null &&
                userRepository.existsById(existingUserId)) {
            return "redirect:/home";
        }

        // Create user
        User user = new User(name, age);
        User savedUser = userRepository.save(user);

        session.setAttribute("userId", savedUser.getId());
        session.setAttribute("userName", savedUser.getName());

     // Get every AI profile
        List<AiProfile> profiles = aiProfileRepository.findAll();

        List<ChatMessage> welcomeMessages = new ArrayList<>();

        List<Map<String, Object>> welcomeNotifications = new ArrayList<>();

        // Every AI sends one welcome message
        for (AiProfile profile : profiles) {

            String messageText =
                    chatReplyService.getRandomIncomingMessage();

            ChatMessage message = new ChatMessage(
                    savedUser.getId(),
                    profile.getId(),
                    messageText,
                    "AI"
            );

            message.setRead(false);

            welcomeMessages.add(message);

            // Prepare phone-style notification information
            Map<String, Object> notification = new HashMap<>();

            notification.put("profileId", profile.getId());
            notification.put("name", profile.getName());
            notification.put("message", messageText);

            String image = profile.getProfileImage();

            notification.put(
                    "image",
                    image != null && !image.isBlank()
                            ? "/api/image/" + image
                            : "/static/images/logo.jpeg"
            );

            welcomeNotifications.add(notification);
        }

        // Save all AI messages
        if (!welcomeMessages.isEmpty()) {
            chatMessageRepository.saveAll(welcomeMessages);
        }

        // Pass notifications to Home page
        model.addAttribute(
                "welcomeNotifications",
                welcomeNotifications
        );
        model.addAttribute("name", name);
        model.addAttribute("profiles", profiles);

        return "home";
    }

    @GetMapping("/home")
    public String showHome(Model model) {

        model.addAttribute(
                "profiles",
                aiProfileRepository.findAll()
        );

        return "home";
    }

    @GetMapping("/api/user/coins")
    @ResponseBody
    public Map<String, Object> getUserCoins(HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return Map.of("loggedIn", false, "coins", 0);
        }

        User user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return Map.of("loggedIn", false, "coins", 0);
        }

        return Map.of(
                "loggedIn", true,
                "coins", user.getCoins()
        );
    }

    @PostMapping("/api/test/add-coins")
    @ResponseBody
    public Map<String, Object> addTestCoins(
            @RequestParam("coins") int coins,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return Map.of(
                    "success", false,
                    "error", "User is not logged in"
            );
        }

        User user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return Map.of(
                    "success", false,
                    "error", "User not found"
            );
        }

        user.setCoins(user.getCoins() + coins);
        userRepository.save(user);

        return Map.of(
                "success", true,
                "coins", user.getCoins(),
                "message", "Test coins added"
        );
    }

    @GetMapping("/user-profile")
    public String showUserProfile(
            Model model,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return "redirect:/quick-login";
        }

        User user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return "redirect:/quick-login";
        }

        model.addAttribute("user", user);

        return "user-profile";
    }

    @PostMapping("/api/user/update-profile")
    @ResponseBody
    public Map<String, Object> updateProfile(
            @RequestParam("name") String name,
            @RequestParam("age") int age,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return Map.of(
                    "success", false,
                    "error", "User is not logged in"
            );
        }

        User user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return Map.of(
                    "success", false,
                    "error", "User not found"
            );
        }

        if (name == null || name.trim().isEmpty()) {
            return Map.of(
                    "success", false,
                    "error", "Name cannot be empty"
            );
        }

        if (age < 18 || age > 100) {
            return Map.of(
                    "success", false,
                    "error", "Age must be between 18 and 100"
            );
        }

        user.setName(name.trim());
        user.setAge(age);

        userRepository.save(user);

        session.setAttribute("userName", user.getName());

        return Map.of(
                "success", true,
                "name", user.getName(),
                "age", user.getAge()
        );
    }
    
    @PostMapping("/api/user/heartbeat")
    @ResponseBody
    public Map<String, Object> updateLastActive(HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return Map.of(
                    "success", false,
                    "loggedIn", false
            );
        }

        User user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return Map.of(
                    "success", false,
                    "loggedIn", false
            );
        }

        user.setLastActiveAt(LocalDateTime.now());
        userRepository.save(user);

        return Map.of(
                "success", true,
                "loggedIn", true
        );
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {

        session.invalidate();

        return "redirect:/";
    }
}
