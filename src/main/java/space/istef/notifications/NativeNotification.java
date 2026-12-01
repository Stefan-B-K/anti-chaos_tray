package space.istef.notifications;

import java.awt.Image;

/**
 * Interface for platform-specific native notifications.
 * Implementations provide custom icons and persistent notifications
 * that appear in the OS notification center (Action Center on Windows).
 */
public interface NativeNotification {
    
    /**
     * Display a notification with the given parameters.
     * 
     * @param title The notification title (e.g., sender name)
     * @param body The notification body (e.g., subject + email)
     * @param iconUrl URL to the notification icon (can be null)
     * @param fallbackIcon Fallback icon if URL loading fails (can be null)
     */
    void show(String title, String body, String iconUrl, Image fallbackIcon);
    
    /**
     * Check if this implementation is available on the current platform.
     * 
     * @return true if the implementation can be used
     */
    boolean isAvailable();
}
