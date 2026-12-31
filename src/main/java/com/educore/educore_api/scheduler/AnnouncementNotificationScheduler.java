package com.educore.educore_api.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.educore.educore_api.service.NotificationService;

@Component
public class AnnouncementNotificationScheduler {

    private final NotificationService notificationService;

    public AnnouncementNotificationScheduler(
            NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Scheduled(
        fixedDelayString =
            "${educore.notifications.announcement-poll-interval-ms:60000}")
    public void dispatchDueAnnouncements() {
        notificationService.dispatchDueAnnouncementNotifications();
    }
}
