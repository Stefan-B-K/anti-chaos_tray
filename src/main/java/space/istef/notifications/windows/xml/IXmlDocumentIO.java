package space.istef.notifications.windows.xml;

import com.sun.jna.Pointer;
import com.sun.jna.WString;
import space.istef.notifications.windows.com.HString;
import space.istef.notifications.windows.com.IInspectable;

/**
 * IXmlDocumentIO - Interface for loading XML into an XmlDocument.
 * Part of Windows.Data.Xml.Dom namespace.
 */
public interface IXmlDocumentIO extends IInspectable {
    // IXmlDocumentIO GUID
    Guid IID_IXML_DOCUMENT_IO = new Guid("{8A5D6A0B-4D5C-4F8A-9C5E-2B5F8C7D6E9A}");

    /**
     * Loads XML from a string.
     * 
     * @param xml The XML string to load
     * @return HRESULT
     */
    HRESULT LoadXml(HString xml);

    /**
     * Loads XML from a file.
     * 
     * @param path The file path to load from
     * @return HRESULT
     */
    HRESULT LoadXmlFile(HString path);

    /**
     * Saves the XML to a file.
     * 
     * @param path The file path to save to
     * @return HRESULT
     */
    HRESULT SaveXmlFile(HString path);
}
