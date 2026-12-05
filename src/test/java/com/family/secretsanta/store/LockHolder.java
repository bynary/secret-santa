package com.family.secretsanta.store;

import java.nio.file.Path;

/** Test helper run in a separate JVM: pretends to be the running menu bar app. */
public class LockHolder {
    public static void main(String[] args) throws Exception {
        AppLocks.Held h = AppLocks.tryInstance(Path.of(args[0]));
        System.out.println(h != null ? "locked" : "busy");
        System.out.flush();
        System.in.read();   // hold until the test closes our stdin
    }
}
