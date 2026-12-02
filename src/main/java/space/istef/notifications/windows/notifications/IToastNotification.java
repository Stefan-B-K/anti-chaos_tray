package space.istef.notifications.windows.notifications;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.PointerByReference;
import space.istef.notifications.windows.com.HString;
import space.istef.notifications.windows.com.IInspectable;

/**
 * IToastNotification - Interface for toast notification objects.
 * Part of Windows.UI.Notifications namespace.
 */
public interface IToastNotification extends IInspectable {
    // IToastNotification GUID
    Guid IID_ITOAST_NOTIFICATION = new Guid("{B7F4A6F2-8C3D-4E1A-9B2C-5D6E7F8A9B0C}");

    /**
     * Gets the content (XML) of the toast notification.
     * 
     * @param content The returned XML document
     * @return HRESULT
     */
    HRESULT get_Content(PointerByReference content);

    /**
     * Gets the expiration time of the toast notification.
     * 
     * @param expirationTime The returned expiration time
     * @return HRESULT
     */
    HRESULT get_ExpirationTime(PointerByReference expirationTime);

    /**
     * Sets the expiration time of the toast notification.
     * 
     * @param expirationTime The expiration time to set
     * @return HRESULT
     */
    HRESULT put_ExpirationTime(Pointer expirationTime);
}
