package zenith.zov.music;

/** The original Zenith easing curves, ported without the old client/lombok dependencies. */
public final class ZenithAnimation {
    public enum Ease { CUBIC_OUT, CUBIC_IN_OUT }
    private final long durationMs;
    private final Ease easing;
    private float from, to, value;
    private long start = System.currentTimeMillis();

    public ZenithAnimation(long durationMs, Ease easing, float initial) {
        this.durationMs = Math.max(1, durationMs);
        this.easing = easing;
        this.from = this.to = this.value = initial;
    }

    public float update(float target) {
        long now = System.currentTimeMillis();
        if (Float.compare(target, to) != 0) {
            value = interpolate(now);
            from = value;
            to = target;
            start = now;
        }
        value = interpolate(now);
        return value;
    }
    public float value() { return update(to); }
    private float interpolate(long now) {
        float p = Math.min(1f, Math.max(0f, (float) (now - start) / durationMs));
        float e = easing == Ease.CUBIC_OUT ? 1f - (float)Math.pow(1f-p, 3f) :
                (p < 0.5f ? 4f*p*p*p : 1f - (float)Math.pow(-2f*p+2f,3f)/2f);
        return from + (to-from)*e;
    }
}
