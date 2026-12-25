package jaxp.sun.org.apache.xerces.internal.xni;

/** Narrow compatibility shim for Xerces' XNI exception used by LemMinX's resolver. */
public class XNIException extends Exception {
  public XNIException(String message) {
    super(message);
  }

  public XNIException(Exception exception) {
    super(exception);
  }
}
