package space.istef.notifications.windows.xml;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.PointerByReference;
import space.istef.notifications.windows.com.HString;
import space.istef.notifications.windows.com.IInspectable;

/**
 * IXmlElement - Interface for XML element manipulation in Windows Runtime.
 * Part of Windows.Data.Xml.Dom namespace.
 */
public interface IXmlElement extends IInspectable {
    // IXmlElement GUID
    Guid IID_IXML_ELEMENT = new Guid("{B7F4A6F2-8C3D-4E1A-9B2C-5D6E7F8A9B0C}");

    /**
     * Gets the tag name of the element.
     * 
     * @param tagName The returned tag name
     * @return HRESULT
     */
    HRESULT get_TagName(PointerByReference tagName);

    /**
     * Gets the inner text of the element.
     * 
     * @param innerText The returned inner text
     * @return HRESULT
     */
    HRESULT get_InnerText(PointerByReference innerText);

    /**
     * Sets the inner text of the element.
     * 
     * @param innerText The inner text to set
     * @return HRESULT
     */
    HRESULT put_InnerText(HString innerText);

    /**
     * Gets the inner XML of the element.
     * 
     * @param innerXml The returned inner XML
     * @return HRESULT
     */
    HRESULT get_InnerXml(PointerByReference innerXml);

    /**
     * Sets the inner XML of the element.
     * 
     * @param innerXml The inner XML to set
     * @return HRESULT
     */
    HRESULT put_InnerXml(HString innerXml);

    /**
     * Gets an attribute by name.
     * 
     * @param attributeName The attribute name
     * @param attributeValue The returned attribute value
     * @return HRESULT
     */
    HRESULT GetAttribute(HString attributeName, PointerByReference attributeValue);

    /**
     * Sets an attribute.
     * 
     * @param attributeName The attribute name
     * @param attributeValue The attribute value
     * @return HRESULT
     */
    HRESULT SetAttribute(HString attributeName, HString attributeValue);

    /**
     * Removes an attribute.
     * 
     * @param attributeName The attribute name
     * @return HRESULT
     */
    HRESULT RemoveAttribute(HString attributeName);

    /**
     * Appends a child element.
     * 
     * @param newChild The child element to append
     * @return HRESULT
     */
    HRESULT AppendChild(Pointer newChild);
}
