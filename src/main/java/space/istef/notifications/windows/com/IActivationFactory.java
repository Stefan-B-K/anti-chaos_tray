package space.istef.notifications.windows.com;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.PointerByReference;

/**
 * IActivationFactory - Interface for activating Windows Runtime classes.
 * Used to create instances of WinRT objects via their activation factories.
 */
public interface IActivationFactory extends IInspectable {
    // IActivationFactory GUID
    Guid IID_IACTIVATION_FACTORY = new Guid("{00000035-0000-0000-C000-000000000046}");

    /**
     * Activate an instance of the class.
     * 
     * @param activationType The type of activation (typically null for default)
     * @param iid The interface ID to request
     * @param object The returned object
     * @return HRESULT
     */
    HRESULT ActivateInstance(PointerByReference object);
}
