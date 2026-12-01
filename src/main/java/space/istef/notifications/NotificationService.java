package space.istef.notifications;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import space.istef.http.AuthenticatedHttpClient;

import java.awt.TrayIcon;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);
    private static final int POLL_INTERVAL_SECONDS = 20;
    
    private final AuthenticatedHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private final String deviceId;
    private final TrayIcon trayIcon;
    
    private final ScheduledExecutorService scheduler;
    private volatile boolean running = false;
    private Runnable onUnauthorizedCallback;

    public NotificationService(AuthenticatedHttpClient httpClient, String baseUrl, String deviceId, TrayIcon trayIcon) {
        this.httpClient = httpClient;
        this.baseUrl = baseUrl;
        this.deviceId = deviceId;
        this.trayIcon = trayIcon;
        this.objectMapper = new ObjectMapper();
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    public void setOnUnauthorizedCallback(Runnable callback) {
        this.onUnauthorizedCallback = callback;
    }

    public void start() {
        if (running) {
            logger.warn("NotificationService already running");
            return;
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
        } catch (IOException | InterruptedException e) {
            logger.error("Error polling for notifications", e);
        }
    }

    private void displayNotification(PendingNotification notification) {
        try {
            String message = notification.getPayload();
            if (message == null || message.isEmpty()) {
                message = "New notification";
            }
            
            logger.info("Displaying notification: {}", message);
            trayIcon.displayMessage("Anti-Chaos", message, TrayIcon.MessageType.INFO);
        } catch (Exception e) {
            logger.error("Failed to display notification", e);
        }
    }
}
