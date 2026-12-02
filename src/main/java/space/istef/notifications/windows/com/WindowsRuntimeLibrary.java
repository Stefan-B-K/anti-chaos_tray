package space.istef.notifications.windows.com;

import com.sun.jna.Library;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import com.sun.jna.ptr.PointerByReference;

/**
 * JNA interface for Windows Runtime COM functions.
 * Provides access to RoInitialize, RoUninitialize, and RoGetActivationFactory.
 */
public interface WindowsRuntimeLibrary extends Library {
    WindowsRuntimeLibrary INSTANCE = com.sun.jna.Native.load("combase", WindowsRuntimeLibrary.class);

    /**
     * Initializes the Windows Runtime on the current thread.
     * 
     * @param initType The initialization type (RO_INIT_SINGLETHREADED, RO_INIT_MULTITHREADED)
     * @return HRESULT
     */
    int RoInitialize(int initType);

    /**
     * Closes the Windows Runtime on the current thread.
     */
    void RoUninitialize();

    /**
     * Retrieves the activation factory for the specified runtime class.
     * 
     * @param activatableClassId The runtime class ID (e.g., "Windows.Data.Xml.Dom.XmlDocument")
     * @param iid The interface ID (typically IID_IACTIVATION_FACTORY)
     * @param factory The returned activation factory
     * @return HRESULT
     */
    int RoGetActivationFactory(WString activatableClassId, IInspectable.Guid iid, PointerByReference factory);

    // Initialization types
    int RO_INIT_SINGLETHREADED = 0;
    int RO_INIT_MULTITHREADED = 1;
}
