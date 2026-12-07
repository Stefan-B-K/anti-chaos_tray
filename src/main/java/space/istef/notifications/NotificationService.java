package space.istef.notifications;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import space.istef.http.AuthenticatedHttpClient;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.TrayIcon;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

public class NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);
    private static final int POLL_INTERVAL_SECONDS = 20;
    
    private final AuthenticatedHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private final String deviceId;
    private final TrayIcon trayIcon;
    
    private ScheduledExecutorService scheduler;
    private volatile boolean running = false;
    private Runnable onUnauthorizedCallback;
    private java.util.function.Consumer<Boolean> onConnectionErrorCallback;
    private final NativeNotification nativeNotification;

    public NotificationService(AuthenticatedHttpClient httpClient, String baseUrl, String deviceId, TrayIcon trayIcon) {
        this.httpClient = httpClient;
        this.baseUrl = baseUrl;
        this.deviceId = deviceId;
        this.trayIcon = trayIcon;
        this.objectMapper = new ObjectMapper();
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
        this.nativeNotification = NotificationFactory.getNativeNotification();
        
        if (nativeNotification != null) {
            logger.info("Using native notification implementation");
        } else {
            logger.info("Native notifications not available, using fallback TrayIcon");
        }
    }

    public void setOnUnauthorizedCallback(Runnable callback) {
        this.onUnauthorizedCallback = callback;
    }
    
    public void setOnConnectionErrorCallback(java.util.function.Consumer<Boolean> callback) {
        this.onConnectionErrorCallback = callback;
    }

    public void start() {
        if (running) {
            logger.warn("NotificationService already running");
            return;
        }
        
        // Create new scheduler if the previous one was shut down
        if (scheduler.isTerminated()) {
            scheduler = Executors.newSingleThreadScheduledExecutor();
            logger.info("Created new scheduler after previous shutdown");
        }
        
        running = true;
        logger.info("Starting notification polling every {} seconds", POLL_INTERVAL_SECONDS);
        
        // Initial poll
        scheduler.submit(this::pollForNotifications);
        
        // Schedule periodic polling
        scheduler.scheduleAtFixedRate(
            this::pollForNotifications,
            POLL_INTERVAL_SECONDS,
            POLL_INTERVAL_SECONDS,
            TimeUnit.SECONDS
        );
    }

    public void stop() {
        running = false;
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        logger.info("NotificationService stopped");
    }

    private void pollForNotifications() {
        if (!running) {
            return;
        }
        
        try {
            String encodedDeviceId = URLEncoder.encode(deviceId, StandardCharsets.UTF_8);
            String url = baseUrl + "/api/push/messages?deviceId=" + encodedDeviceId;

            logger.debug("Polling for notifications: {}", url);
            var response = httpClient.get(url);

            if (response.statusCode() == 401) {
                logger.warn("Unauthorized - token expired during polling");
                if (onUnauthorizedCallback != null) {
                    onUnauthorizedCallback.run();
                }
                return;
            }

            if (response.statusCode() >= 500) {
                logger.error("Server error during polling. Status: {}, Body: {}", 
                    response.statusCode(), response.body());
                if (onConnectionErrorCallback != null) {
                    onConnectionErrorCallback.accept(false); // false = server error
                }
                return;
            }

            if (response.statusCode() == 200) {
                List<PendingNotification> notifications = objectMapper.readValue(
                    response.body(),
                    new TypeReference<List<PendingNotification>>() {}
                );
                
                if (!notifications.isEmpty()) {
                    logger.info("Received {} notifications", notifications.size());
                    for (PendingNotification notification : notifications) {
                        displayNotification(notification);
                    }
                }
            } else if (response.statusCode() != 204) {
                logger.error("Failed to poll notifications. Status: {}, Body: {}", 
                    response.statusCode(), response.body());
            }
        } catch (UnknownHostException e) {
            logger.error("DNS resolution failed - no internet connection", e);
            if (onConnectionErrorCallback != null) {
                onConnectionErrorCallback.accept(true); // true = connection error
            }
        } catch (ConnectException e) {
            logger.error("Connection failed - server unreachable", e);
            if (onConnectionErrorCallback != null) {
                onConnectionErrorCallback.accept(true); // true = connection error
            }
        } catch (IOException | InterruptedException e) {
            logger.error("Error polling for notifications", e);
            if (onConnectionErrorCallback != null) {
                onConnectionErrorCallback.accept(true); // true = connection error
            }
        }
    }

    private void displayNotification(PendingNotification notification) {
        try {
            String payloadString = notification.getPayload();
            if (payloadString == null || payloadString.isEmpty()) {
                logger.warn("Notification payload is null or empty");
                return;
            }

            // Parse the JSON payload string
            NotificationPayload payload = objectMapper.readValue(payloadString, NotificationPayload.class);
            if (payload == null) {
                logger.warn("Failed to parse notification payload");
                return;
            }

            // Extract title: use senderName from data, or "New Email" as fallback
            String title = "New Email";
            if (payload.getData() != null && payload.getData().getSenderName() != null) {
                title = payload.getData().getSenderName();
            }

            // Extract body: subject + "\n" + senderEmail
            String body = payload.getBody() != null ? payload.getBody() : "";
            if (payload.getData() != null && payload.getData().getEmailAddress() != null) {
                body = body + "\n" + payload.getData().getEmailAddress();
            }

            logger.info("Displaying notification - Title: {}, Body: {}", title, body);

            // Use native notification if available, otherwise fall back to TrayIcon
            if (nativeNotification != null) {
                nativeNotification.show(title, body, payload.getIcon(), trayIcon.getImage());
            } else {
                // Fallback to simple TrayIcon notification
                trayIcon.displayMessage(title, body, TrayIcon.MessageType.INFO);
            }
        } catch (Exception e) {
            logger.error("Failed to display notification", e);
        }
    }

    private Image loadIconFromUrl(String urlString) {
        try {
            java.net.URL url = new java.net.URL(urlString);
            BufferedImage originalImage = ImageIO.read(url);
            if (originalImage == null) {
                logger.warn("Failed to load image from URL: {}", urlString);
                return null;
            }
            
            // Crop to circle
            int size = Math.min(originalImage.getWidth(), originalImage.getHeight());
            BufferedImage croppedImage = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = croppedImage.createGraphics();
            
            try {
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setClip(new Ellipse2D.Float(0, 0, size, size));
                
                // Center the image
                int x = (originalImage.getWidth() - size) / 2;
                int y = (originalImage.getHeight() - size) / 2;
                g2d.drawImage(originalImage, 0, 0, size, size, x, y, x + size, y + size, null);
            } finally {
                g2d.dispose();
            }
            
            return croppedImage;
        } catch (IOException e) {
            logger.error("Failed to load icon from URL: {}", urlString, e);
            return null;
        }
    }
}
