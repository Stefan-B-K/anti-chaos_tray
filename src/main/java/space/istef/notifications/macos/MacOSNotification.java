package space.istef.notifications.macos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import space.istef.notifications.NativeNotification;

import java.awt.Image;

/**
 * macOS notification implementation using NSUserNotification.
 * TODO: Implement using JNA to call macOS Cocoa frameworks.
 */
public class MacOSNotification implements NativeNotification {
    private static final Logger logger = LoggerFactory.getLogger(MacOSNotification.class);

    @Override
    public boolean isAvailable() {
        return System.getProperty("os.name").toLowerCase().contains("mac");
    }

    @Override
    public void show(String title, String body, String iconUrl, Image fallbackIcon) {
        logger.info("macOS notification - Title: {}, Body: {}", title, body);
        logger.info("TODO: Implement NSUserNotification via JNA");
        // TODO: Implement using JNA to call:
        // - NSUserNotification
        // - NSUserNotificationCenter
        // - NSImage for icon loading
    }
}
