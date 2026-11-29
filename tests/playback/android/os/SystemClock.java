package android.os;

/** Monotonic clock for desktop JVM tests. */
public final class SystemClock {
    public static long elapsedRealtime() {
        return System.nanoTime() / 1_000_000L;
    }
}
