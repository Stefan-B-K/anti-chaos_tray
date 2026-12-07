package space.istef.notifications;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import space.istef.notifications.linux.LinuxNotification;
import space.istef.notifications.macos.MacOSNotification;
import space.istef.notifications.windows.WindowsSwingToast;

/**
 * Factory for creating platform-specific native notification implementations.
 */
public class NotificationFactory {
    private static final Logger logger = LoggerFactory.getLogger(NotificationFactory.class);
    
    private static NativeNotification instance = null;

    /**
     * Get the appropriate NativeNotification implementation for the current platform.
     * 
     * @return NativeNotification instance, or null if none available
     */
    public static synchronized NativeNotification getNativeNotification() {
        if (instance != null) {
            return instance;
        }

        String os = System.getProperty("os.name").toLowerCase();
        logger.info("Detecting OS: {}", os);

        if (os.contains("win")) {
            instance = new WindowsSwingToast();
            logger.info("Using Windows Swing toast notifications");
        } else if (os.contains("mac")) {
            instance = new MacOSNotification();
            logger.info("Using macOS notifications");
        } else if (os.contains("nux") || os.contains("nix")) {
            instance = new LinuxNotification();
            logger.info("Using Linux notifications");
        } else {
            logger.warn("OS: {}, native notifications not available (using TrayIcon fallback)", os);
            return null;
        }

        if (!instance.isAvailable()) {
            logger.warn("Native notification implementation is not available");
            instance = null;
        }

        return instance;
    }
}
