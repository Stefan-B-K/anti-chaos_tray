package space.istef.notifications.windows.notifications;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.PointerByReference;
import space.istef.notifications.windows.com.IInspectable;

/**
 * IToastNotifier - Interface for displaying toast notifications.
 * Part of Windows.UI.Notifications namespace.
 */
public interface IToastNotifier extends IInspectable {
    // IToastNotifier GUID
    Guid IID_ITOAST_NOTIFIER = new Guid("{E3F4F4A9-5D6E-4F8A-9B2C-5D6E7F8A9B0C}");

    /**
     * Shows a toast notification.
     * 
     * @param notification The toast notification to show
     * @return HRESULT
     */
    HRESULT Show(Pointer notification);

    /**
     * Hides a toast notification.
     * 
     * @param notification The toast notification to hide
     * @return HRESULT
     */
    HRESULT Hide(Pointer notification);

    /**
     * Gets the scheduled toast notifications.
     * 
     * @param notifications The returned scheduled notifications
     * @return HRESULT
     */
    HRESULT GetScheduledToastNotifications(PointerByReference notifications);

    /**
     * Adds a scheduled toast notification.
     * 
     * @param scheduledNotification The scheduled notification to add
     * @return HRESULT
     */
    HRESULT AddScheduledToastNotification(Pointer scheduledNotification);

    /**
     * Removes a scheduled toast notification.
     * 
     * @param scheduledNotification The scheduled notification to remove
     * @return HRESULT
     */
    HRESULT RemoveScheduledToastNotification(Pointer scheduledNotification);

    /**
     * Clears all scheduled toast notifications.
     * 
     * @return HRESULT
     */
    HRESULT Clear();
}
