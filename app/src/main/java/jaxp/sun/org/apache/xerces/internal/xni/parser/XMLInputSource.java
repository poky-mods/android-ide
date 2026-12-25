package jaxp.sun.org.apache.xerces.internal.xni.parser;

/** Narrow compatibility shim for Xerces' input source used by LemMinX's resolver. */
public class XMLInputSource {
  private final String publicId;
  private final String systemId;
  private final String baseSystemId;

  public XMLInputSource(String publicId, String systemId, String baseSystemId) {
    this.publicId = publicId;
    this.systemId = systemId;
    this.baseSystemId = baseSystemId;
  }

  public String getPublicId() {
    return publicId;
  }

  public String getSystemId() {
    return systemId;
  }

  public String getBaseSystemId() {
    return baseSystemId;
  }
}
