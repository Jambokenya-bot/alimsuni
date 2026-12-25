package com.android.prison.utils;

public class StackTraceFilter {
    private static boolean sInstalled;

    static {
        install();
    }

    public static synchronized void install() {
        if (sInstalled) {
            return;
        }
        try {
            Thread.UncaughtExceptionHandler previousHandler =
                Thread.getDefaultUncaughtExceptionHandler();
            if (previousHandler == null) {
                return;
            }

            Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
                StackTraceElement[] original = e.getStackTrace();
                e.setStackTrace(filterStackTrace(original));
                previousHandler.uncaughtException(t, e);
            });
            sInstalled = true;
        } catch (RuntimeException error) {
            Logger.w("StackTraceFilter", "Could not install stack trace filter", error);
        }
    }

    private static StackTraceElement[] filterStackTrace(StackTraceElement[] stack) {
        return java.util.Arrays.stream(stack)
            .filter(element -> !isSuspicious(element.getClassName()))
            .toArray(StackTraceElement[]::new);
    }

    private static boolean isSuspicious(String className) {
        return className.toLowerCase().contains("xposed") ||
               className.toLowerCase().contains("epic") ||
               className.toLowerCase().contains("virtual") ||
               className.toLowerCase().contains("prison") ||
               className.toLowerCase().contains("hook");
    }
}
