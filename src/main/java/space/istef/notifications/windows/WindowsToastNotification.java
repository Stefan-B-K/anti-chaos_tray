package space.istef.notifications.windows;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import com.sun.jna.platform.win32.*;
import com.sun.jna.ptr.PointerByReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import space.istef.notifications.NativeNotification;

import java.awt.Image;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.net.URL;

/**
 * Windows Toast notification implementation using JNA.
 * Displays notifications with custom icons that persist in Action Center.
 */
public class WindowsToastNotification implements NativeNotification {
    private static final Logger logger = LoggerFactory.getLogger(WindowsToastNotification.class);
    private static final String APP_ID = "space.istef.AntiChaosTray";
    
    private static final int S_OK = 0;
    private static final int RO_INIT_SINGLETHREADED = 0;
    
    private boolean initialized = false;
    private Pointer toastNotifier = null;

    @Override
    public boolean isAvailable() {
        // Return false until full Windows Runtime COM implementation is complete
        // This ensures fallback to TrayIcon.displayMessage() works
        return false;
    }

    @Override
    public void show(String title, String body, String iconUrl, Image fallbackIcon) {
        if (!isAvailable()) {
            logger.warn("Windows Toast notifications are not available on this platform");
            return;
        }

        try {
            initialize();
            
            // Download and save icon to temp file
            String iconPath = downloadIcon(iconUrl, fallbackIcon);
            
            // Build toast XML
            String xml = buildToastXml(title, body, iconPath);
            
            // Show the toast
            showToast(xml);
            
            // Clean up temp file
            if (iconPath != null && !iconPath.isEmpty()) {
                try {
                    Files.deleteIfExists(Path.of(iconPath));
                } catch (IOException e) {
                    logger.warn("Failed to delete temp icon file: {}", iconPath);
                }
            }
        } catch (Exception e) {
            logger.error("Failed to show Windows toast notification", e);
        }
    }

    private synchronized void initialize() {
        if (initialized) {
            return;
        }

        try {
            // Initialize Windows Runtime
            Ole32.INSTANCE.CoInitializeEx(null, RO_INIT_SINGLETHREADED);
            
            // Get ToastNotificationManager
            // Note: This is a simplified approach. Full implementation requires
            // calling Windows Runtime COM interfaces which is complex in JNA.
            // For now, we'll use a fallback to TrayIcon if this fails.
            
            initialized = true;
            logger.info("Windows Toast notification initialized");
        } catch (Exception e) {
            logger.error("Failed to initialize Windows Runtime", e);
        }
    }

    private String downloadIcon(String iconUrl, Image fallbackIcon) {
        try {
            if (iconUrl != null && !iconUrl.isEmpty()) {
                URL url = new URL(iconUrl);
                BufferedImage image = ImageIO.read(url);
                if (image != null) {
                    return saveImageToTemp(image);
                }
            }
        } catch (Exception e) {
            logger.warn("Failed to download icon from URL: {}", iconUrl, e);
        }

        // Fallback to default icon
        if (fallbackIcon != null) {
            try {
                BufferedImage bufferedImage = toBufferedImage(fallbackIcon);
                return saveImageToTemp(bufferedImage);
            } catch (Exception e) {
                logger.warn("Failed to save fallback icon", e);
            }
        }

        return null;
    }

    private String saveImageToTemp(BufferedImage image) throws IOException {
        Path tempDir = Files.createTempDirectory("antichaos_icons");
        Path iconPath = tempDir.resolve("notification_icon.png");
        ImageIO.write(image, "PNG", iconPath.toFile());
        return iconPath.toString();
    }

    private BufferedImage toBufferedImage(Image img) {
        if (img instanceof BufferedImage) {
            return (BufferedImage) img;
        }
        
        BufferedImage bufferedImage = new BufferedImage(
            img.getWidth(null), 
            img.getHeight(null), 
            BufferedImage.TYPE_INT_ARGB
        );
        java.awt.Graphics2D g2d = bufferedImage.createGraphics();
        g2d.drawImage(img, 0, 0, null);
        g2d.dispose();
        return bufferedImage;
    }

    private String buildToastXml(String title, String body, String iconPath) {
        // Windows Toast XML template
        StringBuilder xml = new StringBuilder();
        xml.append("<toast>");
        xml.append("<visual>");
        xml.append("<binding template=\"ToastGeneric\">");
        
        if (iconPath != null && !iconPath.isEmpty()) {
            xml.append("<image src=\"").append(escapeXml(iconPath)).append("\" placement=\"appLogoOverride\" hint-crop=\"circle\"/>");
        }
        
        xml.append("<text>").append(escapeXml(title)).append("</text>");
        xml.append("<text>").append(escapeXml(body)).append("</text>");
        xml.append("</binding>");
        xml.append("</visual>");
        xml.append("</toast>");
        
        return xml.toString();
    }

    private String escapeXml(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&apos;");
    }

    private void showToast(String xml) {
        // Note: Full implementation requires calling Windows Runtime COM interfaces
        // which is very complex in pure JNA. This is a placeholder for the actual
        // implementation that would use:
        // - Windows.Data.Xml.Dom.XmlDocument
        // - Windows.UI.Notifications.ToastNotification
        // - Windows.UI.Notifications.ToastNotificationManager
        // - Windows.UI.Notifications.ToastNotifier
        
        logger.info("Toast XML: {}", xml);
        logger.info("Note: Full Windows Toast implementation requires complex COM interface calls");
        
        // For now, this is a stub. The actual implementation would require
        // extensive JNA bindings for Windows Runtime APIs.
    }
}
