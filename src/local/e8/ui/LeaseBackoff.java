package local.e8.ui;

public final class LeaseBackoff {
    private static final long[] DELAYS_MS = {1000, 2000, 4000, 8000, 15000, 30000, 60000};
    private long item = -1;
    private long position;
    private int step;

    public long nextDelay(long queueId, long reportedPosition) {
        long current = Math.max(reportedPosition, 0);
        if (queueId != item || current - position >= 5000) {
            item = queueId;
            position = current;
            step = 0;
        }
        step = Math.min(step + 1, DELAYS_MS.length);
        long delay = DELAYS_MS[step - 1];
        NetworkTrace.log("lease84 retry step=" + step + " delayMs=" + delay
                + " queue=" + item + " positionMs=" + position);
        return delay;
    }

    public boolean rebuildPlayer() {
        return step == 3;
    }

    public long resumePosition() {
        return position;
    }
}
