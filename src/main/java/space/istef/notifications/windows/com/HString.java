package space.istef.notifications.windows.com;

import com.sun.jna.Library;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.WString;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Helper class for Windows Runtime HSTRING handling.
 * HSTRING is the string type used by Windows Runtime APIs.
 */
public class HString {
    
    /**
     * JNA interface for Windows String API functions.
     */
    public interface WindowsStringLibrary extends Library {
        WindowsStringLibrary INSTANCE = com.sun.jna.Native.load("combase", WindowsStringLibrary.class);

        /**
         * Creates a new HSTRING from a null-terminated UTF-16 string.
         * 
         * @param sourceString Pointer to the source string
         * @param length Length of the string in characters
         * @param hstring The resulting HSTRING
         * @return HRESULT
         */
        int WindowsCreateString(Pointer sourceString, int length, PointerByReference hstring);

        /**
         * Deletes a previously created HSTRING.
         * 
         * @param hstring The HSTRING to delete
         * @return HRESULT
         */
        int WindowsDeleteString(Pointer hstring);

        /**
         * Gets the backing buffer for the specified HSTRING.
         * 
         * @param hstring The HSTRING
         * @param length The length of the string (output)
         * @return Pointer to the string buffer
         */
        Pointer WindowsGetStringRawBuffer(Pointer hstring, IntByReference length);

        /**
         * Gets the length of the HSTRING in characters.
         * 
         * @param hstring The HSTRING
         * @return Length in characters
         */
        int WindowsGetStringLen(Pointer hstring);
    }

    /**
     * WindowsStringHeader structure for HSTRING.
     */
    public static class WindowsStringHeader extends Structure {
        public int flags;
        public int length;
        public int charCount;
        public Pointer buffer;

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("flags", "length", "charCount", "buffer");
        }
    }

    private final Pointer hstring;
    private final WindowsStringLibrary lib;

    /**
     * Creates an HSTRING from a Java string.
     * 
     * @param javaString The Java string to convert
     */
    public HString(String javaString) {
        this.lib = WindowsStringLibrary.INSTANCE;
        
        if (javaString == null || javaString.isEmpty()) {
            this.hstring = Pointer.NULL;
            return;
        }

        // Convert to UTF-16 bytes
        byte[] utf16Bytes = javaString.getBytes(StandardCharsets.UTF_16LE);
        
        // Create HSTRING
        PointerByReference hstringRef = new PointerByReference();
        int length = utf16Bytes.length / 2; // Length in UTF-16 characters
        
        // Create a temporary buffer for the string
        long bufferAddr = com.sun.jna.Native.malloc(utf16Bytes.length);
        Pointer buffer = new Pointer(bufferAddr);
        buffer.write(0, utf16Bytes, 0, utf16Bytes.length);
        
        int hr = lib.WindowsCreateString(buffer, length, hstringRef);
        
        com.sun.jna.Native.free(bufferAddr);
        
        if (hr != 0) {
            throw new RuntimeException("Failed to create HSTRING. HRESULT: 0x" + Integer.toHexString(hr));
        }
        
        this.hstring = hstringRef.getValue();
    }

    /**
     * Wraps an existing HSTRING pointer.
     * 
     * @param hstring The HSTRING pointer
     */
    public HString(Pointer hstring) {
        this.lib = WindowsStringLibrary.INSTANCE;
        this.hstring = hstring;
    }

    /**
     * Gets the HSTRING pointer.
     * 
     * @return The HSTRING pointer
     */
    public Pointer getPointer() {
        return hstring;
    }

    /**
     * Converts the HSTRING back to a Java string.
     * 
     * @return The Java string
     */
    public String toJavaString() {
        if (hstring == null || hstring == Pointer.NULL) {
            return "";
        }

        IntByReference lengthRef = new IntByReference();
        Pointer buffer = lib.WindowsGetStringRawBuffer(hstring, lengthRef);
        
        if (buffer == null || buffer == Pointer.NULL) {
            return "";
        }

        int length = lengthRef.getValue();
        byte[] utf16Bytes = buffer.getByteArray(0, length * 2);
        return new String(utf16Bytes, StandardCharsets.UTF_16LE);
    }

    /**
     * Gets the length of the HSTRING in characters.
     * 
     * @return Length in characters
     */
    public int getLength() {
        if (hstring == null || hstring == Pointer.NULL) {
            return 0;
        }
        return lib.WindowsGetStringLen(hstring);
    }

    /**
     * Deletes the HSTRING and frees resources.
     * Should be called when the HSTRING is no longer needed.
     */
    public void delete() {
        if (hstring != null && hstring != Pointer.NULL) {
            lib.WindowsDeleteString(hstring);
        }
    }

    /**
     * Checks if the HSTRING is null or empty.
     * 
     * @return true if null or empty
     */
    public boolean isNull() {
        return hstring == null || hstring == Pointer.NULL;
    }
}
