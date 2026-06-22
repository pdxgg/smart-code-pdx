package com.example.codefavorites.codegen;

import com.intellij.notification.Notification;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.project.Project;

import javax.swing.Timer;

public final class CodeGenerationNotifier {
    private static final String GROUP_ID = "PdxAssistantNotifications";
    private static final int EXPIRE_DELAY_MILLIS = 1000;

    private CodeGenerationNotifier() {
    }

    public static void notifySuccess(Project project, String content) {
        Notification notification = NotificationGroupManager.getInstance()
                .getNotificationGroup(GROUP_ID)
                .createNotification(content, NotificationType.INFORMATION);
        notification.notify(project);

        Timer timer = new Timer(EXPIRE_DELAY_MILLIS, event -> notification.expire());
        timer.setRepeats(false);
        timer.start();
    }
}
