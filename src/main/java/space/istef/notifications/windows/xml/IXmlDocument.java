package space.istef.notifications.windows.xml;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.PointerByReference;
import space.istef.notifications.windows.com.IInspectable;

/**
 * IXmlDocument - Interface for XML document manipulation in Windows Runtime.
 * Part of Windows.Data.Xml.Dom namespace.
 */
public interface IXmlDocument extends IInspectable {
    // IXmlDocument GUID
    Guid IID_IXML_DOCUMENT = new Guid("{C62B4186-5B92-4F75-A6E8-4C1C0F8D8E5C}");

    /**
     * Gets the document element (root element).
     * 
     * @param documentElement The returned document element
     * @return HRESULT
     */
    HRESULT get_DocumentElement(PointerByReference documentElement);

    /**
     * Sets the document element (root element).
     * 
     * @param documentElement The document element to set
     * @return HRESULT
     */
    HRESULT put_DocumentElement(Pointer documentElement);

    /**
     * Gets the XML content as a string.
     * 
     * @param xml The returned XML string
     * @return HRESULT
     */
    HRESULT get_InnerXml(PointerByReference xml);

    /**
     * Loads XML from a string.
     * This is typically done via IXmlDocumentIO instead.
     */
}
