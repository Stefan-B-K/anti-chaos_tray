package space.istef;

public final class Messages {

    private Messages() {
    }

    public static final String APP_NAME = "Anti-Chaos Известия";
    public static final String TRAY_TOOLTIP = APP_NAME;
    // Tray popups
    public static final String MENU_UNINSTALL = "Деинсталиране";
    public static final String MENU_QUIT = "Изход";
    public static final String MENU_DARK_MODE = "Тъмна тема";
    // Login dialog
    public static final String LABEL_USERNAME = "Потребител:";
    public static final String LABEL_PASSWORD = "Парола:";
    public static final String BUTTON_LOGIN = "Вход в системата";
    public static final String LABEL_FORGOT_PASSWORD = "Забравена парола";
    public static final String ERROR_EMPTY_INPUT ="Въведете потребител и парола";
    public static final String ERROR_CONNECTION ="Няма връзка със сървъра";
    public static final String ERROR_SERVER ="Проблем със сървъра";
    // Forgot password dialog
    public static final String LABEL_EMAIL = "е-поща:";
    public static final String BUTTON_NEW_PASSWORD = "Заяви нова парола";
    public static final String STATUS_ERROR_INVALID_EMAIL = "Въведете валиден e-mail";
    public static final String STATUS_SENDING = "Изпращане...";

    public static final String MESSAGE_FISRT = "За да получавате известия, отворете приложението в барузъра и включете известията. Ако е отворено - рестартирайте!";

    public static final String ICON_RESOURCE_PATH = "/icons/tray-icon.png";
    public static final String MAIL_ICON_RESOURCE_PATH = "/icons/new_mail.png";
}
