package com.aivideochat.service;

import com.aivideochat.entity.AiProfile;
import com.aivideochat.entity.ChatMessage;
import com.aivideochat.entity.User;
import com.aivideochat.repository.AiProfileRepository;
import com.aivideochat.repository.ChatMessageRepository;
import com.aivideochat.repository.UserRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class AiMessageScheduler {

    private final UserRepository userRepository;
    private final AiProfileRepository aiProfileRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ChatReplyService chatReplyService;

    public AiMessageScheduler(
            UserRepository userRepository,
            AiProfileRepository aiProfileRepository,
            ChatMessageRepository chatMessageRepository,
            ChatReplyService chatReplyService) {

        this.userRepository = userRepository;
        this.aiProfileRepository = aiProfileRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.chatReplyService = chatReplyService;
    }

    // Runs every 5 minutes
    public void sendRandomMessages() {

        // Consider users active if they were active within 2 minutes
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(2);

        List<User> activeUsers =
                userRepository.findByLastActiveAtAfter(cutoff);

        List<AiProfile> profiles = aiProfileRepository.findAll();

        if (activeUsers.isEmpty() || profiles.isEmpty()) {
            return;
        }

        List<ChatMessage> messages = new ArrayList<>();

        // Send one AI message to every active user
        for (User user : activeUsers) {

            AiProfile profile = profiles.get(
                    ThreadLocalRandom.current().nextInt(profiles.size())
            );

            String message = chatReplyService.getRandomIncomingMessage();

            ChatMessage incomingMessage = new ChatMessage(
                    user.getId(),
                    profile.getId(),
                    message,
                    "AI"
            );

            // Keep incoming AI messages unread
            incomingMessage.setRead(false);

            messages.add(incomingMessage);

            System.out.println(
                    "DateVibe: AI message prepared for user "
                    + user.getId()
                    + " from "
                    + profile.getName()
            );
        }

        chatMessageRepository.saveAll(messages);

        System.out.println(
                "DateVibe: Sent AI messages to "
                + messages.size()
                + " active users."
        );
    }
}