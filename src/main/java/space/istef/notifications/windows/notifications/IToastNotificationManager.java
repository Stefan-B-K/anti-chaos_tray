package space.istef.notifications.windows.notifications;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.PointerByReference;
import space.istef.notifications.windows.com.HString;
import space.istef.notifications.windows.com.IInspectable;

/**
 * IToastNotificationManager - Interface for creating ToastNotifier instances.
 * Part of Windows.UI.Notifications namespace.
 */
public interface IToastNotificationManager extends IInspectable {
    // IToastNotificationManager GUID
    Guid IID_ITOAST_NOTIFICATION_MANAGER = new Guid("{50AC103F-A2C1-4D6F-A5A3-080E3B5C8E4D}");

    /**
     * Creates a ToastNotifier for the specified application ID.
     * 
     * @param applicationId The application ID (AppUserModelID)
     * @param notifier The returned ToastNotifier
     * @return HRESULT
     */
    HRESULT CreateToastNotifier(HString applicationId, PointerByReference notifier);

    /**
     * Creates a ToastNotifier for the specified application ID with additional options.
     * 
     * @param applicationId The application ID (AppUserModelID)
     * @param options Additional options (typically null)
     * @param notifier The returned ToastNotifier
     * @return HRESULT
     */
    HRESULT CreateToastNotifierWithId(HString applicationId, Pointer options, PointerByReference notifier);
}
