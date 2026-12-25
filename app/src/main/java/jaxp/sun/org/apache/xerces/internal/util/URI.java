package jaxp.sun.org.apache.xerces.internal.util;

/** Narrow compatibility shim for Xerces' URI helper used by LemMinX's resolver. */
public class URI {
  public static class MalformedURIException extends Exception {
    public MalformedURIException(String message) {
      super(message);
    }
  }
}
