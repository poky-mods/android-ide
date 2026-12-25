package jaxp.sun.org.apache.xerces.internal.impl;

import java.net.URI;
import java.net.URISyntaxException;
import jaxp.sun.org.apache.xerces.internal.util.URI.MalformedURIException;

/** Narrow compatibility shim for Xerces' system-id expansion used by LemMinX's resolver. */
public class XMLEntityManager {
  public static String expandSystemId(String systemId, String baseSystemId, boolean strict)
      throws MalformedURIException {
    if (systemId == null) {
      return null;
    }
    if (baseSystemId == null || baseSystemId.isEmpty()) {
      return systemId;
    }
    try {
      return new URI(baseSystemId).resolve(systemId).toString();
    } catch (URISyntaxException e) {
      throw new MalformedURIException(e.getMessage());
    }
  }
}
