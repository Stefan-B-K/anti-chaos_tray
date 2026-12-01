package space.istef.notifications.linux;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import space.istef.notifications.NativeNotification;

import java.awt.Image;

/**
 * Linux notification implementation using libnotify.
 * TODO: Implement using JNA to call libnotify or desktop-specific APIs.
 */
public class LinuxNotification implements NativeNotification {
    private static final Logger logger = LoggerFactory.getLogger(LinuxNotification.class);

    @Override
    public boolean isAvailable() {
        String os = System.getProperty("os.name").toLowerCase();
        return os.contains("nux") || os.contains("nix");
    }

    @Override
    public void show(String title, String body, String iconUrl, Image fallbackIcon) {
        logger.info("Linux notification - Title: {}, Body: {}", title, body);
        logger.info("TODO: Implement libnotify via JNA");
        // TODO: Implement using JNA to call:
        // - libnotify (notify_send equivalent)
        // - Or desktop-specific: KNotifications (KDE), etc.
    }
}
