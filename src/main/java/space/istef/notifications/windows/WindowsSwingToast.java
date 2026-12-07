package space.istef.notifications.windows;

import space.istef.notifications.NativeNotification;
import space.istef.UI.AppTheme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.net.URL;
import javax.imageio.ImageIO;

/**
 * Windows Swing-based toast notification with custom UI and user photo support.
 * Displays beautiful toasts while keeping TrayIcon for system tray integration.
 */
public class WindowsSwingToast implements NativeNotification {
    private static final int TOAST_WIDTH = 380;
    private static final int TOAST_HEIGHT = 90;
    private static final int CORNER_RADIUS = 12;
    private static final int AUTO_DISMISS_MS = 5000;
    private static final int SLIDE_IN_DURATION_MS = 300;
    private static final int FADE_OUT_DURATION_MS = 300;

    private static final Color LIGHT_BG = new Color(255, 255, 255);
    private static final Color DARK_BG = new Color(45, 45, 45);
    private static final Color LIGHT_TEXT = new Color(30, 30, 30);
    private static final Color DARK_TEXT = new Color(240, 240, 240);
    private static final Color LIGHT_SUBTEXT = new Color(120, 120, 120);
    private static final Color DARK_SUBTEXT = new Color(160, 160, 160);
    private static final Color SHADOW_COLOR = new Color(0, 0, 0, 50);

    @Override
    public boolean isAvailable() {
        return true; // Swing is always available on Windows
    }

    @Override
    public void show(String title, String body, String iconUrl, Image fallbackIcon) {
        SwingUtilities.invokeLater(() -> {
            ToastWindow toast = new ToastWindow(title, body, iconUrl, fallbackIcon);
            toast.display();
        });
    }

    private static class ToastWindow extends JWindow {
        private float opacity = 0f;
        private Timer slideInTimer;
        private Timer dismissTimer;
        private Timer fadeOutTimer;

        public ToastWindow(String title, String body, String iconUrl, Image fallbackIcon) {
            setupWindow(title, body, iconUrl, fallbackIcon);
        }

        private void setupWindow(String title, String body, String iconUrl, Image fallbackIcon) {
            setAlwaysOnTop(true);
            setType(Window.Type.POPUP);
            setSize(TOAST_WIDTH, TOAST_HEIGHT);
            setFocusableWindowState(false);

            // Position at bottom-right of screen
            GraphicsConfiguration gc = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice().getDefaultConfiguration();
            Rectangle screenBounds = gc.getBounds();
            Insets screenInsets = Toolkit.getDefaultToolkit().getScreenInsets(gc);
            int x = screenBounds.width - TOAST_WIDTH - 20;
            int y = screenBounds.height - TOAST_HEIGHT - screenInsets.bottom - 20;
            setLocation(x, y);

            // Create rounded panel
            RoundedPanel panel = new RoundedPanel();
            panel.setLayout(new BorderLayout());
            panel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

            // Content panel
            JPanel contentPanel = new JPanel(new BorderLayout());
            contentPanel.setOpaque(false);

            // Icon panel
            JPanel iconPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            iconPanel.setOpaque(false);
            iconPanel.setPreferredSize(new Dimension(64, TOAST_HEIGHT - 24));

            JLabel iconLabel = new JLabel();
            iconLabel.setPreferredSize(new Dimension(56, 56));
            if (iconUrl != null && !iconUrl.isEmpty()) {
                try {
                    BufferedImage iconImage = ImageIO.read(new URL(iconUrl));
                    if (iconImage != null) {
                        // Create circular cropped image
                        BufferedImage circularIcon = createCircularImage(iconImage, 56);
                        iconLabel.setIcon(new ImageIcon(circularIcon));
                    }
                } catch (Exception e) {
                    // Use fallback icon if URL loading fails
                    if (fallbackIcon != null) {
                        BufferedImage circularIcon = createCircularImage(toBufferedImage(fallbackIcon), 56);
                        iconLabel.setIcon(new ImageIcon(circularIcon));
                    } else {
                        iconLabel.setIcon(createDefaultIcon());
                    }
                }
            } else if (fallbackIcon != null) {
                BufferedImage circularIcon = createCircularImage(toBufferedImage(fallbackIcon), 56);
                iconLabel.setIcon(new ImageIcon(circularIcon));
            } else {
                iconLabel.setIcon(createDefaultIcon());
            }
            iconPanel.add(iconLabel);

            // Text panel
            JPanel textPanel = new JPanel(new BorderLayout(0, 4));
            textPanel.setOpaque(false);

            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
            textPanel.add(titleLabel, BorderLayout.NORTH);

            JTextArea messageArea = new JTextArea(body);
            messageArea.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            messageArea.setLineWrap(true);
            messageArea.setWrapStyleWord(true);
            messageArea.setEditable(false);
            messageArea.setOpaque(false);
            messageArea.setFocusable(false);
            textPanel.add(messageArea, BorderLayout.CENTER);

            contentPanel.add(iconPanel, BorderLayout.WEST);
            contentPanel.add(textPanel, BorderLayout.CENTER);

            panel.add(contentPanel, BorderLayout.CENTER);

            // Close button
            JButton closeButton = new JButton("✕");
            closeButton.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            closeButton.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
            closeButton.setContentAreaFilled(false);
            closeButton.setFocusPainted(false);
            closeButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
            closeButton.addActionListener(e -> dismiss());
            panel.add(closeButton, BorderLayout.EAST);

            setContentPane(panel);

            // Apply theme
            applyTheme(panel, titleLabel, messageArea, closeButton);

            // Click handler
            panel.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    dismiss();
                }
            });

            // Set shape for rounded corners
            setShape(new RoundRectangle2D.Double(0, 0, TOAST_WIDTH, TOAST_HEIGHT, CORNER_RADIUS, CORNER_RADIUS));
        }

        private void applyTheme(JPanel panel, JLabel titleLabel, JTextArea messageArea, JButton closeButton) {
            boolean isDark = AppTheme.loadSavedMode() == AppTheme.Mode.DARK;

            if (isDark) {
                panel.setBackground(DARK_BG);
                titleLabel.setForeground(DARK_TEXT);
                messageArea.setForeground(DARK_SUBTEXT);
                closeButton.setForeground(DARK_SUBTEXT);
            } else {
                panel.setBackground(LIGHT_BG);
                titleLabel.setForeground(LIGHT_TEXT);
                messageArea.setForeground(LIGHT_SUBTEXT);
                closeButton.setForeground(LIGHT_SUBTEXT);
            }
        }

        private BufferedImage createCircularImage(BufferedImage image, int diameter) {
            BufferedImage circular = new BufferedImage(diameter, diameter, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = circular.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Scale image to fit
            Image scaled = image.getScaledInstance(diameter, diameter, Image.SCALE_SMOOTH);
            int x = (diameter - scaled.getWidth(null)) / 2;
            int y = (diameter - scaled.getHeight(null)) / 2;

            // Create circular clip
            g2d.setClip(new java.awt.geom.Ellipse2D.Float(0, 0, diameter, diameter));
            g2d.drawImage(scaled, x, y, null);
            g2d.dispose();

            return circular;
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
            Graphics2D g2d = bufferedImage.createGraphics();
            g2d.drawImage(img, 0, 0, null);
            g2d.dispose();
            return bufferedImage;
        }

        private ImageIcon createDefaultIcon() {
            BufferedImage defaultIcon = new BufferedImage(56, 56, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = defaultIcon.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            boolean isDark = AppTheme.loadSavedMode() == AppTheme.Mode.DARK;
            g2d.setColor(isDark ? DARK_SUBTEXT : LIGHT_SUBTEXT);
            g2d.fill(new java.awt.geom.Ellipse2D.Float(0, 0, 56, 56));

            g2d.setColor(isDark ? DARK_BG : LIGHT_BG);
            g2d.setFont(new Font("Segoe UI", Font.BOLD, 24));
            FontMetrics fm = g2d.getFontMetrics();
            String text = "🔔";
            int textWidth = fm.stringWidth(text);
            int textHeight = fm.getHeight();
            g2d.drawString(text, (56 - textWidth) / 2, (56 + textHeight) / 2 - fm.getDescent());

            g2d.dispose();
            return new ImageIcon(defaultIcon);
        }

        public void display() {
            setVisible(true);

            // Start animation after window is visible
            SwingUtilities.invokeLater(() -> {
                setOpacity(0f);
                // Slide in animation
                slideInTimer = new Timer(16, e -> {
                    opacity += 1f / (SLIDE_IN_DURATION_MS / 16f);
                    if (opacity >= 1f) {
                        opacity = 1f;
                        slideInTimer.stop();
                        startDismissTimer();
                    }
                    setOpacity(opacity);
                });
                slideInTimer.start();
            });
        }

        private void startDismissTimer() {
            dismissTimer = new Timer(AUTO_DISMISS_MS, e -> fadeOut());
            dismissTimer.setRepeats(false);
            dismissTimer.start();
        }

        private void fadeOut() {
            fadeOutTimer = new Timer(16, e -> {
                opacity -= 1f / (FADE_OUT_DURATION_MS / 16f);
                if (opacity <= 0f) {
                    opacity = 0f;
                    fadeOutTimer.stop();
                    dispose();
                }
                setOpacity(opacity);
            });
            fadeOutTimer.start();
        }

        public void dismiss() {
            if (slideInTimer != null) slideInTimer.stop();
            if (dismissTimer != null) dismissTimer.stop();
            fadeOut();
        }
    }

    private static class RoundedPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(getBackground());
            g2d.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, CORNER_RADIUS, CORNER_RADIUS));
            g2d.dispose();
            super.paintComponent(g);
        }
    }
}
