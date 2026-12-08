package space.istef.notifications.windows;

import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import space.istef.Messages;
import space.istef.UI.LoginDialog;
import space.istef.notifications.NativeNotification;
import space.istef.UI.AppTheme;
import space.istef.notifications.NotificationService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import javax.imageio.ImageIO;


/**
 * Windows Swing-based toast notification with custom UI and user photo support.
 * Displays beautiful toasts while keeping TrayIcon for system tray integration.
 */
public class WindowsSwingToast implements NativeNotification {
    private static final int TOAST_WIDTH = 360;
    private static final int TOAST_HEIGHT = 130;
    private static final int CORNER_RADIUS = 12;
    private static final int AUTO_DISMISS_MS = 10_000;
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
        private static final Logger logger = LoggerFactory.getLogger(ToastWindow.class);
        private final AppTheme theme = AppTheme.loadSavedMode() == AppTheme.Mode.LIGHT ? AppTheme.LIGHT : AppTheme.DARK;

        public ToastWindow(String title, String body, String iconUrl, Image fallbackIcon) {
            setupWindow(title, body, iconUrl, fallbackIcon);
        }

        private void setupWindow(String title, String body, String iconUrl, Image fallbackIcon) {
            setAlwaysOnTop(true);
            setType(Window.Type.POPUP);
            setSize(TOAST_WIDTH, TOAST_HEIGHT);
            setFocusableWindowState(false);

            // Position at bottom-right of screen, respecting screen bounds and taskbar insets
            GraphicsConfiguration gc = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getDefaultScreenDevice().getDefaultConfiguration();
            Rectangle screenBounds = gc.getBounds();
            Insets screenInsets = Toolkit.getDefaultToolkit().getScreenInsets(gc);
            int x = screenBounds.x + screenBounds.width - screenInsets.right - TOAST_WIDTH - 20;
            int y = screenBounds.y + screenBounds.height - screenInsets.bottom - TOAST_HEIGHT - 14;
            setLocation(x, y);

            // Outer rounded panel
            RoundedPanel panel = new RoundedPanel();
            panel.setLayout(new BorderLayout());
            panel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            panel.setBackground(theme.surface);
            // Content panel (icon + text)
            JPanel contentPanel = new JPanel(new BorderLayout());
            contentPanel.setOpaque(false);

            /// Icon panel — vertically centered
            JPanel iconPanel = new JPanel(new GridBagLayout());
            iconPanel.setOpaque(false);
            iconPanel.setPreferredSize(new Dimension(64, TOAST_HEIGHT - 24));

            JLabel iconLabel = new JLabel();
            iconLabel.setPreferredSize(new Dimension(56, 56));
            iconLabel.setIcon(resolveIcon(iconUrl, fallbackIcon));
            iconPanel.add(iconLabel); // GridBagLayout centers single component both horizontally & vertically

// Parse body into subject (line 1-2) and optional email address
            String subjectText = body != null ? body : "";
            String emailText = null;
            int newlineIdx = subjectText.indexOf('\n');
            if (newlineIdx >= 0) {
                emailText = subjectText.substring(newlineIdx + 1).trim();
                subjectText = subjectText.substring(0, newlineIdx).trim();
            }

            JPanel subjectArea = getSubjectTextPanel(subjectText);
            int subjectTextWidth = subjectArea.getPreferredSize().width;
logger.warn("============================ {}", subjectTextWidth);
// Text panel: title at top, subject in middle, email pinned to bottom
            JPanel textPanel = new JPanel(new BorderLayout(0, 0));
            textPanel.setOpaque(false);
            textPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));

            JPanel topRowPanel = new JPanel(new BorderLayout());
            topRowPanel.setOpaque(false);

            // Close button
            JButton closeButton = new JButton("✕");
            closeButton.setFont(new Font("Arial Unicode MS", Font.PLAIN, 12));
            closeButton.setForeground(theme.buttonFg);
            closeButton.setMargin(new Insets(0, 0, 0, 0));
            closeButton.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            closeButton.setContentAreaFilled(false);
            closeButton.setFocusPainted(false);
            closeButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
            closeButton.addActionListener(e -> dismiss());

            topRowPanel.add(closeButton, BorderLayout.EAST);
            topRowPanel.setBorder(BorderFactory.createEmptyBorder(subjectTextWidth < 276 ? 20 : 8, 0, 2, 0));

            JLabel titleLabel = new JLabel(title != null ? title : "New Email");
            titleLabel.setFont(new Font("Arial Unicode MS", Font.BOLD, 15));
            titleLabel.setForeground(theme.buttonFg);
            titleLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
            topRowPanel.add(titleLabel, BorderLayout.CENTER);

            textPanel.add(topRowPanel, BorderLayout.NORTH);

            textPanel.add(subjectArea, BorderLayout.CENTER);

            JLabel emailLabel = null;
            if (emailText != null && !emailText.isEmpty()) {
                emailLabel = new JLabel(emailText);
                emailLabel.setFont(new Font("Arial Unicode MS", Font.ITALIC, 13));
                emailLabel.setForeground(theme.buttonFg);
                emailLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, subjectTextWidth < 276 ? 30 : 18, 0));
                textPanel.add(emailLabel, BorderLayout.SOUTH);
            }

            contentPanel.add(iconPanel, BorderLayout.WEST);
            contentPanel.add(textPanel, BorderLayout.CENTER);
            panel.add(contentPanel, BorderLayout.CENTER);

            setContentPane(panel);

            // Dismiss on click
            panel.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    dismiss();              //TODO =========================================================
                }
            });

            // Rounded corners clip
            setShape(new RoundRectangle2D.Double(0, 0, TOAST_WIDTH, TOAST_HEIGHT, CORNER_RADIUS, CORNER_RADIUS));
        }

        @NotNull
        private JPanel getSubjectTextPanel(String subjectText) {
            String safeText = subjectText != null ? subjectText : "";
            Font font = new Font("Arial Unicode MS", Font.PLAIN, 13);

            JTextPane subjectPane = new JTextPane();
            subjectPane.setText(safeText);
            subjectPane.setFont(font);
            subjectPane.setForeground(theme.buttonFg);
            subjectPane.setEditable(false);
            subjectPane.setOpaque(false);
            subjectPane.setFocusable(false);
            subjectPane.setBorder(null);
            subjectPane.setHighlighter(null);
            subjectPane.setAlignmentY(CENTER_ALIGNMENT);

            javax.swing.text.SimpleAttributeSet attrs = new javax.swing.text.SimpleAttributeSet();
            javax.swing.text.StyleConstants.setFontFamily(attrs, font.getFamily());
            javax.swing.text.StyleConstants.setFontSize(attrs, font.getSize());
            javax.swing.text.StyleConstants.setForeground(attrs, theme.buttonFg);
            javax.swing.text.StyleConstants.setLineSpacing(attrs, -0.15f);
            subjectPane.getStyledDocument().setParagraphAttributes(0, safeText.length(), attrs, false);

            subjectPane.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    dismiss();              //TODO =========================================================
                }
            });

            JPanel subjectWrapper = new JPanel(new GridBagLayout());
            subjectWrapper.setOpaque(false);

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 1.0;
            gbc.weighty = 1.0;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.anchor = GridBagConstraints.CENTER;

            subjectWrapper.add(subjectPane, gbc);

            return subjectWrapper;
        }

        private ImageIcon resolveIcon(String iconUrl, Image fallbackIcon) {
            if (iconUrl != null && !iconUrl.isEmpty()) {
                try {
                    BufferedImage iconImage = ImageIO.read(new URL(iconUrl));
                    if (iconImage != null) {
                        return new ImageIcon(createCircularImage(iconImage, 56));
                    }
                } catch (Exception ignored) {
                    // Fall through to fallbackIcon or default icon
                }
            }
            if (fallbackIcon != null) {
                return new ImageIcon(createCircularImage(toBufferedImage(fallbackIcon), 56));
            }
            return createDefaultIcon(48);
        }



        private static String escapeHtml(String text) {
            if (text == null) {
                return "";
            }
            return text
                    .replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;");
        }

        private BufferedImage createCircularImage(BufferedImage image, int diameter) {
            // 1. Scale smoothly first to the target diameter
            BufferedImage scaled = new BufferedImage(diameter, diameter, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gScale = scaled.createGraphics();
            gScale.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            gScale.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            gScale.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Preserve aspect ratio by fitting/covering the square cleanly
            int srcW = image.getWidth();
            int srcH = image.getHeight();
            double scale = Math.max((double) diameter / srcW, (double) diameter / srcH);
            int drawW = (int) Math.round(srcW * scale);
            int drawH = (int) Math.round(srcH * scale);
            int drawX = (diameter - drawW) / 2;
            int drawY = (diameter - drawH) / 2;

            gScale.drawImage(image, drawX, drawY, drawW, drawH, null);
            gScale.dispose();

            // 2. Apply anti-aliased circular alpha mask using SrcIn
            BufferedImage circular = new BufferedImage(diameter, diameter, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = circular.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            g2d.setColor(Color.WHITE);
            g2d.fill(new Ellipse2D.Double(0, 0, diameter, diameter));

            g2d.setComposite(java.awt.AlphaComposite.SrcIn);
            g2d.drawImage(scaled, 0, 0, null);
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

        private ImageIcon createDefaultIcon(int size) {
            try (InputStream in = LoginDialog.class.getResourceAsStream(Messages.MAIL_ICON_RESOURCE_PATH)) {
                if (in != null) {
                    BufferedImage img = toBufferedImage(ImageIO.read(in));
                    return createTintedIcon(img, size, theme.buttonFg);
                }
            } catch (IOException ignored) {}

            BufferedImage defaultIcon = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = defaultIcon.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2d.setColor(theme.buttonBg);
            g2d.fill(new Ellipse2D.Float(0, 0, size, size));

            g2d.setColor(theme.buttonFg);
            g2d.setFont(new Font("Arial Unicode MS", Font.PLAIN, size ));
            FontMetrics fm = g2d.getFontMetrics();
            String text = "✉";
            int textWidth = fm.stringWidth(text);
            int textHeight = fm.getHeight();
            g2d.drawString(text, (size - textWidth) / 2, (size + textHeight) / 2 - fm.getDescent());

            g2d.dispose();
            return new ImageIcon(defaultIcon);
        }

        private static ImageIcon createTintedIcon(BufferedImage source, int size, Color color) {
            // 1. Scale source to target size
            BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gScale = scaled.createGraphics();
            gScale.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            gScale.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            gScale.drawImage(source, 0, 0, size, size * 8/9, null);
            gScale.dispose();

            // 2. Fill with target color, then keep only the scaled icon's alpha channel
            BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = result.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(color);
            g2d.fillRect(0, 0, size, size);

            g2d.setComposite(AlphaComposite.DstIn);
            g2d.drawImage(scaled, 0, 0, null);
            g2d.dispose();

            return new ImageIcon(result);
        }

        public void display() {
            setVisible(true);

            SwingUtilities.invokeLater(() -> {
                setOpacity(0f);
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
