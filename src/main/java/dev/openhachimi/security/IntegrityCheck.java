/*
 * Decompiled with CFR.
 */
package dev.openhachimi.security;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.util.List;

public final class IntegrityCheck {
    private static volatile boolean tripped = false;
    private static volatile String reason = "";

    private IntegrityCheck() {
    }

    public static String reason() {
        return reason;
    }

    public static void check() {
        IntegrityCheck.checkAgentArgument();
        IntegrityCheck.checkClassPath();
        IntegrityCheck.checkInstrumentationClass();
        IntegrityCheck.checkAttachFile();
    }

    private static String currentPid() {
        try {
            String name = ManagementFactory.getRuntimeMXBean().getName();
            if (name == null) {
                return "";
            }
            int at = name.indexOf(64);
            return at > 0 ? name.substring(0, at) : "";
        }
        catch (Throwable ignored) {
            return "";
        }
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    private static boolean isLoaded(String name) {
        try {
            ClassLoader ctx;
            ClassLoader sys = ClassLoader.getSystemClassLoader();
            if (sys != null) {
                try {
                    Class<?> c = Class.forName(name, false, sys);
                    if (c != null) {
                        return true;
                    }
                }
                catch (ClassNotFoundException c) {
                }
                catch (Throwable c) {
                    // empty catch block
                }
            }
            if ((ctx = Thread.currentThread().getContextClassLoader()) == null || ctx == sys) return false;
            try {
                Class<?> c = Class.forName(name, false, ctx);
                if (c == null) return false;
                return true;
            }
            catch (ClassNotFoundException classNotFoundException) {}
            finally {
                return false;
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        return false;
    }

    private static void trip(String why) {
        if (!tripped) {
            reason = why;
            tripped = true;
        }
    }

    public static boolean tripped() {
        return tripped;
    }

    private static void checkClassPath() {
        String[] markers = new String[]{"arthas", "javassist", "byte-buddy-agent", "javaagent", "btrace", "greys", "jvm-sandbox", "async-profiler"};
        try {
            String cp = System.getProperty("java.class.path", "").toLowerCase();
            if (cp.isEmpty()) {
                return;
            }
            for (String m : markers) {
                if (!cp.contains(m)) continue;
                IntegrityCheck.trip("suspicious-agent:" + m);
                return;
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static void checkInstrumentationClass() {
        if (IntegrityCheck.isLoaded("java.lang.instrument.Instrumentation")) {
            IntegrityCheck.trip("instrumentation-loaded");
            return;
        }
        if (IntegrityCheck.isLoaded("sun.instrument.InstrumentationImpl")) {
            IntegrityCheck.trip("instrumentation-impl-loaded");
        }
    }

    private static void checkAttachFile() {
        try {
            File attach;
            String tmp = System.getProperty("java.io.tmpdir", "");
            String user = System.getProperty("user.name", "");
            if (tmp.isEmpty()) {
                return;
            }
            String pid = IntegrityCheck.currentPid();
            if (pid != null && !pid.isEmpty() && (attach = new File(tmp, ".attach_pid" + pid)).exists()) {
                IntegrityCheck.trip("attach-pid-file");
                return;
            }
            if (!user.isEmpty()) {
                File perf = new File(new File(tmp, "hsperfdata_" + user), pid == null ? "" : pid);
                if (pid != null && perf.exists() && perf.length() == 0L) {
                    IntegrityCheck.trip("perfdata-empty");
                }
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static void checkAgentArgument() {
        try {
            List<String> args = ManagementFactory.getRuntimeMXBean().getInputArguments();
            for (String a : args) {
                if (a == null) continue;
                String low = a.toLowerCase();
                if (low.startsWith("-javaagent") || low.startsWith("-agentlib") || low.startsWith("-agentpath")) {
                    IntegrityCheck.trip("agent-arg");
                    return;
                }
                if (!low.contains("-javaagent:") && !low.contains("-agentpath:")) continue;
                IntegrityCheck.trip("agent-arg-inline");
                return;
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }
}

