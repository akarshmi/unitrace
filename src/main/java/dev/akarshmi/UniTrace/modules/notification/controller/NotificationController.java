package dev.akarshmi.UniTrace.modules.notification.controller;

import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import dev.akarshmi.UniTrace.modules.notification.dto.NotificationPageResponse;
import dev.akarshmi.UniTrace.modules.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/uni/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public NotificationPageResponse list(Authentication authentication,
                                         @PageableDefault(size = 20, sort = "createdAt",
                                                 direction = Sort.Direction.DESC) Pageable pageable) {
        return notificationService.listForUser(authentication.getName(), pageable);
    }

    @PatchMapping("/{id}/read")
    public void markRead(@PathVariable UUID id, Authentication authentication) {
        notificationService.markRead(id, authentication.getName());
    }
}
