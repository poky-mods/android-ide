package org.eclipse.lsp4j.jsonrpc;

/** Narrow compatibility shim for the LSP4J cancellation callback used by LemMinX. */
@FunctionalInterface
public interface CancelChecker {
  void checkCanceled();
}
