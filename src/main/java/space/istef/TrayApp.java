package space.istef;

import space.istef.UI.AppTheme;
import space.istef.UI.LoginDialog;
import space.istef.UI.TrayPopup;
import space.istef.auth.AuthService;
import space.istef.auth.Credentials;
import space.istef.config.ConfigManager;
import space.istef.config.DeviceIdGenerator;
import space.istef.http.AuthenticatedHttpClient;
import space.istef.localserver.LocalServer;
import space.istef.notifications.NotificationService;

import java.awt.AWTException;
import java.awt.Image;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.TrayIcon.MessageType;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TrayApp {

    private AppTheme.Mode currentMode;
    private TrayPopup popup;
    private LocalServer localServer;
    private TrayIcon trayIcon;
    private NotificationService notificationService;
    private ScheduledExecutorService reconnectScheduler;
    private volatile boolean isOffline = false;
    private String offlineErrorType;
    private String deviceId;
    private AuthenticatedHttpClient httpClient;
    
    private static final Logger logger = LoggerFactory.getLogger(TrayApp.class);

    public static void main(String[] args) {
        TrayApp app = new TrayApp();
        // Add shutdown hook to stop services
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (app.notificationService != null) {
                app.notificationService.stop();
            }
            if (app.localServer != null) {
                app.localServer.stop();
            }
            if (app.reconnectScheduler != null) {
                app.reconnectScheduler.shutdown();
            }
        }));
        SwingUtilities.invokeLater(() -> app.start());
    }

    public void start() {
        this.currentMode = AppTheme.loadSavedMode();
        AppTheme activeTheme = AppTheme.of(currentMode);

        // Initialize services
        ConfigManager configManager = new ConfigManager();
        String baseUrl = loadBaseUrl();
        AuthService authService = new AuthService(configManager, baseUrl);
        this.httpClient = new AuthenticatedHttpClient(authService);

        // Generate or retrieve device ID
        this.deviceId = DeviceIdGenerator.generateDeviceId();
        
        // Initialize reconnect scheduler
        this.reconnectScheduler = Executors.newSingleThreadScheduledExecutor();

        // Check for existing authentication
        boolean loggedIn = false;
        boolean isFirstLogin = false;
        AuthService.LoginError initialLoginError = AuthService.LoginError.NONE;
        
        if (authService.isAuthenticated()) {
            // Silent background auth - user already has valid token
            loggedIn = true;
        } else {
            // Show login dialog for new login or expired token
            Credentials credentials = authService.loadCredentials();
            String preFilledUsername = credentials != null ? credentials.getUsername() : null;
            isFirstLogin = (preFilledUsername == null); // First login if no saved credentials
            LoginDialog loginDialog = new LoginDialog(activeTheme, authService, preFilledUsername);
            AuthService.LoginResult loginResult = loginDialog.showLoginDialog();
            loggedIn = loginResult.isSuccess();
            initialLoginError = loginResult.getError();
            
            if (!loggedIn && initialLoginError != AuthService.LoginError.NONE) {
                // Connection or server error - continue to tray icon setup, then go offline
                // Don't return yet - we need to set up the tray icon first
            }
        }

        if (!loggedIn && initialLoginError == AuthService.LoginError.NONE) {
            System.exit(0);
            return;
        }

        // Start local server for browser communication
        localServer = new LocalServer(configManager, deviceId);
        localServer.start();

        if (!SystemTray.isSupported()) {
            // Optional fallback window when SystemTray is unavailable
            return;
        }

        Image iconImage = loadTrayIconImage();
        trayIcon = new TrayIcon(iconImage, Messages.TRAY_TOOLTIP);
        trayIcon.setImageAutoSize(true);

        this.popup = new TrayPopup(
                activeTheme,
                visible -> trayIcon.setToolTip(visible ? null : Messages.TRAY_TOOLTIP)
        );

        trayIcon.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                popup.showNearPointer();
            }
        });

        try {
            SystemTray.getSystemTray().add(trayIcon);
            
            // If there was an initial login error, go to offline mode immediately
            if (!loggedIn && initialLoginError != AuthService.LoginError.NONE) {
                goToOfflineMode(initialLoginError, authService, activeTheme, true);
                return;
            }
            
            // Show first-time login notification
            if (isFirstLogin) {
                String message = Messages.MESSAGE_FISRT;
                trayIcon.displayMessage("Anti-Chaos", message, TrayIcon.MessageType.WARNING);
            }
            
            // Start notification polling service
            notificationService = new NotificationService(httpClient, baseUrl, deviceId, trayIcon);
            
            // Set up 401 error handler for notification polling
            notificationService.setOnUnauthorizedCallback(() -> {
                System.out.println("Token expired during polling, clearing auth data");
                authService.logout();
                handleReauth(authService, activeTheme);
            });
            
            // Set up connection error handler for notification polling
            notificationService.setOnConnectionErrorCallback((isConnectionError) -> {
                String errorType = isConnectionError ? "CONNECTION" : "SERVER";
                // Show popup on first connection error (treat as launch error if it happens early)
                goToOfflineMode(isConnectionError ? AuthService.LoginError.CONNECTION : AuthService.LoginError.SERVER, authService, activeTheme, true);
            });
            
            notificationService.start();
        } catch (AWTException ex) {
            System.err.println("Failed to add tray icon: " + ex);
        }
    }

    public AppTheme.Mode getCurrentMode() {
        return currentMode;
    }

    public void switchTheme(AppTheme.Mode newMode) {
        if (newMode == null || newMode == this.currentMode) {
            return;
        }
        this.currentMode = newMode;
        AppTheme.saveMode(newMode);
        if (popup != null) {
            popup.applyTheme(AppTheme.of(newMode));
        }
    }

    private Image loadTrayIconImage() {
        String iconPath = Messages.ICON_RESOURCE_PATH;
        try {
            return loadTrayIcon(iconPath);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to load tray icon from " + iconPath, ex);
        }
    }

    private static Image loadTrayIcon(String resourcePath) throws IOException {
        try (InputStream in = TrayApp.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IOException("Icon resource not found on classpath: " + resourcePath);
            }
            Image image = ImageIO.read(in);
            if (image == null) {
                throw new IOException("Unsupported or corrupted image format: " + resourcePath);
            }
            return image;
        }
    }

    private String loadBaseUrl() {
        Properties props = new Properties();
        
        // Load application.properties first
        try (InputStream in = TrayApp.class.getResourceAsStream("/application.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            // application.properties is optional
        }
        
        // Load local.properties if it exists (overrides application.properties)
        try (InputStream in = TrayApp.class.getResourceAsStream("/local.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            // local.properties is optional
        }
        
        String baseUrl = props.getProperty("app.base-url");
        if (baseUrl == null || baseUrl.isEmpty()) {
            throw new IllegalStateException("app.base-url not configured in application.properties or local.properties");
        }
        return baseUrl;
    }
    
    private void handleReauth(AuthService authService, AppTheme activeTheme) {
        Credentials credentials = authService.loadCredentials();
        String preFilledUsername = credentials != null ? credentials.getUsername() : null;
        LoginDialog loginDialog = new LoginDialog(activeTheme, authService, preFilledUsername);
        AuthService.LoginResult loginResult = loginDialog.showLoginDialog();
        
        if (loginResult.isSuccess()) {
            // Login successful - go back online if we were offline
            if (isOffline) {
                goOnline();
            }
        } else {
            if (loginResult.getError() != AuthService.LoginError.NONE) {
                goToOfflineMode(loginResult.getError(), authService, activeTheme, false);
            } else {
                System.exit(0);
            }
        }
    }
    
    private void goToOfflineMode(AuthService.LoginError error, AuthService authService, AppTheme activeTheme, boolean showPopup) {
        isOffline = true;
        offlineErrorType = (error == AuthService.LoginError.CONNECTION) ? Messages.ERROR_CONNECTION : Messages.ERROR_SERVER;
        
        // Stop notification service
        if (notificationService != null) {
            notificationService.stop();
        }
        
        // Change tray icon to offline (try simple setImage first)
        try {
            Image offlineIcon = loadTrayIcon("/icons/tray-icon-offline.png");
            trayIcon.setImage(offlineIcon);
            trayIcon.setToolTip(Messages.APP_NAME + "\n" + offlineErrorType);
            logger.info("Switched to offline icon: {}", offlineErrorType);
        } catch (IOException e) {
            logger.error("Failed to load offline icon", e);
            // Fallback: just update tooltip
            trayIcon.setToolTip(Messages.APP_NAME + "\n" + offlineErrorType);
        }
        
        // Show error popup after icon change
        if (showPopup) {
            SwingUtilities.invokeLater(() -> {
                trayIcon.displayMessage(Messages.APP_NAME, offlineErrorType, MessageType.ERROR);
            });
        }
        
        // Start reconnection retry every 60 seconds
        reconnectScheduler.scheduleAtFixedRate(() -> {
            tryReconnect(authService, activeTheme);
        }, 60, 60, TimeUnit.SECONDS);
    }
    
    private void tryReconnect(AuthService authService, AppTheme activeTheme) {
        if (!isOffline) {
            return;
        }
        
        logger.info("Attempting to reconnect...");
        
        // Try to check if server is reachable by making a simple request
        // Use the existing httpClient which has the stored token
        new Thread(() -> {
            try {
                String encodedDeviceId = java.net.URLEncoder.encode(deviceId, java.nio.charset.StandardCharsets.UTF_8);
                String url = loadBaseUrl() + "/api/push/messages?deviceId=" + encodedDeviceId;
                
                var response = httpClient.get(url);
                
                // If we got any response (even 401), the server is reachable
                logger.info("Server is reachable, status: {}", response.statusCode());
                
                if (response.statusCode() == 401) {
                    // Token expired, need to re-login
                    logger.info("Token expired, user needs to re-login");
                    SwingUtilities.invokeLater(() -> {
                        handleReauth(authService, activeTheme);
                    });
                } else {
                    // Server is up and token is valid (or we got other response)
                    // Go back online and start polling
                    SwingUtilities.invokeLater(() -> goOnline());
                }
            } catch (java.net.UnknownHostException | java.net.ConnectException e) {
                logger.info("Server still unreachable");
                // Stay offline, will retry in 60 seconds
            } catch (Exception e) {
                logger.error("Error during reconnection check", e);
                // Stay offline, will retry in 60 seconds
            }
        }).start();
    }
    
    private void goOnline() {
        isOffline = false;
        offlineErrorType = null;
        
        // Restore normal tray icon
        try {
            Image normalIcon = loadTrayIconImage();
            // On Windows, need to remove and re-add tray icon for image change to take effect
            SystemTray.getSystemTray().remove(trayIcon);
            trayIcon.setImage(normalIcon);
            trayIcon.setToolTip(Messages.TRAY_TOOLTIP);
            SystemTray.getSystemTray().add(trayIcon);
            logger.info("Restored normal tray icon");
        } catch (Exception e) {
            logger.error("Failed to restore normal icon", e);
            // Fallback: just update tooltip
            trayIcon.setToolTip(Messages.TRAY_TOOLTIP);
        }
        
        // Stop reconnect scheduler
        if (reconnectScheduler != null) {
            reconnectScheduler.shutdownNow();
            reconnectScheduler = Executors.newSingleThreadScheduledExecutor();
        }
        
        // Restart notification service
        if (notificationService != null) {
            notificationService.start();
        }
        
        logger.info("Back online");
    }
}