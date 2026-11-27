/*
 * Decompiled with CFR.
 */
package dev.openhachimi.security;

import java.lang.management.ManagementFactory;
import java.lang.management.RuntimeMXBean;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AntiDebug {
    private static volatile boolean tripped = false;
    private static volatile String reason = "";
    private static volatile boolean started = false;
    private static final String[] TOOL_CLASSES = new String[]{"com.taobao.arthas.core.server.ArthasServer", "net.bytebuddy.agent.ByteBuddyAgent"};
    private static final String[] TOOL_THREADS = new String[]{"attach listener", "arthas", "jdwp", "signal dispatcher", "reference handler"};
    private static volatile boolean shut = false;

    private AntiDebug() {
    }

    public static void start() {
        if (started) {
            return;
        }
        started = true;
        AntiDebug.checkOnce();
        Thread t = new Thread(new Runnable(){

            @Override
            public void run() {
                while (true) {
                    try {
                        Thread.sleep(4000L);
                    }
                    catch (InterruptedException e) {
                        return;
                    }
                    if (tripped) {
                        AntiDebug.disableAll();
                        continue;
                    }
                    AntiDebug.checkOnce();
                    if (!tripped) continue;
                    AntiDebug.disableAll();
                }
            }
        }, "h-guard");
        t.setDaemon(true);
        t.start();
    }

    public static String reason() {
        return reason;
    }

    private static void trip(String why) {
        if (!tripped) {
            tripped = true;
            reason = why;
        }
    }

    private static void disableAll() {
        if (shut) {
            return;
        }
        shut = true;
        Runtime.getRuntime().halt(1);
    }

    public static void checkOnce() {
        if (tripped) {
            return;
        }
        AntiDebug.checkJvmArgs();
        if (tripped) {
            return;
        }
        AntiDebug.checkLoadedClasses();
        if (tripped) {
            return;
        }
        AntiDebug.checkThreads();
    }

    public static boolean tripped() {
        return tripped;
    }

    private static void checkThreads() {
        try {
            Set<Thread> threads = Thread.getAllStackTraces().keySet();
            for (Thread thread : threads) {
                String n = thread.getName();
                if (n == null || !n.toLowerCase().contains("arthas")) continue;
                AntiDebug.trip("thread:" + n);
                return;
            }
        }
        catch (Throwable threads) {
            // empty catch block
        }
        try {
            Map<Thread, StackTraceElement[]> all = Thread.getAllStackTraces();
            for (Map.Entry entry : all.entrySet()) {
                for (StackTraceElement f : (StackTraceElement[])entry.getValue()) {
                    String cn = f.getClassName();
                    if (!cn.startsWith("com.sun.tools.attach") && !cn.startsWith("com.taobao.arthas") && !cn.startsWith("net.bytebuddy.agent")) continue;
                    AntiDebug.trip("frame:" + cn);
                    return;
                }
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static void checkJvmArgs() {
        try {
            RuntimeMXBean bean = ManagementFactory.getRuntimeMXBean();
            List<String> args = bean.getInputArguments();
            for (String a : args) {
                String s;
                if (a == null || !(s = a.toLowerCase()).contains("-javaagent") && !s.contains("-agentpath") && !s.contains("jdwp")) continue;
                AntiDebug.trip("jvm-arg");
                return;
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static void checkLoadedClasses() {
        for (String name : TOOL_CLASSES) {
            try {
                Class.forName(name, false, ClassLoader.getSystemClassLoader());
                AntiDebug.trip("tool:" + name);
                return;
            }
            catch (Throwable throwable) {
            }
        }
    }
}

