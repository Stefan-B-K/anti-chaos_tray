package space.istef.notifications.windows.com;

import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.Structure.ByValue;
import com.sun.jna.WString;
import com.sun.jna.ptr.PointerByReference;

import java.util.Arrays;
import java.util.List;

/**
 * IInspectable - Base interface for all Windows Runtime objects.
 * Provides methods for getting type information and the runtime class name.
 */
public interface IInspectable extends com.sun.jna.platform.win32.COM.IUnknown {
    // IUnknown GUID
    Guid IID_IUNKNOWN = new Guid("{00000000-0000-0000-C000-000000000046}");
    // IInspectable GUID
    Guid IID_IINSPECTABLE = new Guid("{AF86E2E0-B12D-4C6A-9C5A-D7AA65101E90}");

    /**
     * Get the runtime class name of the object.
     */
    HRESULT GetRuntimeClassName(PointerByReference className);

    /**
     * Get the trust level of the object.
     */
    HRESULT GetTrustLevel(PointerByReference trustLevel);

    /**
     * Get the IInspectable interface pointer for the specified interface.
     */
    HRESULT GetIids(PointerByReference iidCount, PointerByReference iids);

    // HRESULT values
    int S_OK = 0;
    int E_FAIL = unchecked((int) 0x80004005);
    int E_NOINTERFACE = unchecked((int) 0x80004002);
    int E_POINTER = unchecked((int) 0x80004003);

    static int unchecked(int value) {
        return value;
    }

    /**
     * HRESULT wrapper for COM return values.
     */
    class HRESULT extends Structure {
        public int value;

        public HRESULT() {
            super();
        }

        public HRESULT(int value) {
            this.value = value;
        }

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("value");
        }

        public boolean succeeded() {
            return value >= 0;
        }

        public boolean failed() {
            return value < 0;
        }
    }

    /**
     * GUID structure for COM interface identifiers.
     */
    class Guid extends Structure implements ByValue {
        public int Data1;
        public short Data2;
        public short Data3;
        public byte[] Data4 = new byte[8];

        public Guid() {
            super();
        }

        public Guid(String guidString) {
            super();
            // Parse GUID string format: {xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx}
            String clean = guidString.replace("{", "").replace("}", "").replace("-", "");
            Data1 = (int) Long.parseLong(clean.substring(0, 8), 16);
            Data2 = (short) Integer.parseInt(clean.substring(8, 12), 16);
            Data3 = (short) Integer.parseInt(clean.substring(12, 16), 16);
            for (int i = 0; i < 8; i++) {
                Data4[i] = (byte) Integer.parseInt(clean.substring(16 + i * 2, 18 + i * 2), 16);
            }
        }

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("Data1", "Data2", "Data3", "Data4");
        }
    }
}
