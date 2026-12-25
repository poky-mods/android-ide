package jaxp.sun.org.apache.xerces.internal.xni.parser;

import java.io.IOException;
import jaxp.sun.org.apache.xerces.internal.xni.XNIException;
import jaxp.sun.org.apache.xerces.internal.xni.XMLResourceIdentifier;

/** Narrow compatibility shim for Xerces' entity resolver used by LemMinX's resolver. */
public interface XMLEntityResolver {
  XMLInputSource resolveEntity(XMLResourceIdentifier resourceIdentifier)
      throws XNIException, IOException;
}
