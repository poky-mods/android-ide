package jaxp.sun.org.apache.xerces.internal.xni;

/** Narrow compatibility shim for Xerces' resource identifier used by LemMinX's resolver. */
public interface XMLResourceIdentifier {
  String getPublicId();

  String getBaseSystemId();

  String getLiteralSystemId();

  String getExpandedSystemId();

  String getNamespace();
}
