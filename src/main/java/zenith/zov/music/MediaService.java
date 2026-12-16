package zenith.zov.music;

import dev.redstones.mediaplayerinfo.IMediaSession;
import dev.redstones.mediaplayerinfo.MediaInfo;
import dev.redstones.mediaplayerinfo.MediaPlayerInfo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MediaService {
    public enum Command { PREVIOUS, PLAY_PAUSE, NEXT }
    public record Track(String owner, String title, String artist, byte[] artwork,
                        long positionMs, long durationMs, boolean playing, long updatedAt) {
        public boolean hasArtwork() { return artwork != null && artwork.length > 0; }
    }

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "Zenith-MediaSession");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicBoolean started = new AtomicBoolean();
    private volatile Track track;
    private volatile String lastError = "";
    private volatile boolean mediaBackendUnavailable = false;
    private IMediaSession selectedSession;
    private byte[] lastArtwork;

    public void start() {
        if (started.compareAndSet(false, true)) {
            executor.scheduleWithFixedDelay(this::poll, 0, 400, TimeUnit.MILLISECONDS);
        }
    }

    public Track current() {
        Track t = track;
        // The 1.21.8 source intentionally retains the latest song if no session is reported.
        // Expire only after a lengthy absence so closing Spotify does not leave a ghost pill forever.
        return t == null || System.currentTimeMillis() - t.updatedAt() > 20000L ? null : t;
    }

    public String lastError() { return lastError; }

    private void poll() {
        if (mediaBackendUnavailable) return;
        try {
            List<IMediaSession> sessions = new ArrayList<>(MediaPlayerInfo.Instance.getMediaSessions());
            // Original Zenith MusicStatus chooses an actively playing session before a paused one.
            IMediaSession chosen = sessions.stream()
                .filter(s -> s.getMedia() != null && s.getMedia().getTitle() != null && !s.getMedia().getTitle().isBlank())
                .max(Comparator.comparing(s -> s.getMedia().getPlaying()))
                .orElse(null);
            if (chosen == null) {
                selectedSession = null;
                return;
            }
            selectedSession = chosen;
            MediaInfo info = chosen.getMedia();
            byte[] art = info.getArtworkPng();
            // Artwork allocation and GPU uploads happen only on actual artwork changes.
            if (!Arrays.equals(art, lastArtwork)) {
                lastArtwork = art == null || art.length > 4_000_000 ? null : art.clone();
            }
            track = new Track(
                safe(chosen.getOwner()), safe(info.getTitle()), safe(info.getArtist()),
                lastArtwork, Math.max(0L, info.getPosition()), Math.max(0L, info.getDuration()),
                info.getPlaying(), System.currentTimeMillis()
            );
            lastError = "";
        } catch (Throwable error) {
            String message = error.getClass().getSimpleName() + ": " + error.getMessage();
            if (!message.equals(lastError)) {
                lastError = message;
                System.err.println("[ZenithMusic] Media session: " + message);
            }
            // Native media-session backend may be absent on CI/Linux or unsupported OS.
            // Avoid retrying a failed static initializer on every 400 ms poll.
            if (error instanceof ExceptionInInitializerError || error instanceof NoClassDefFoundError
                    || error instanceof UnsatisfiedLinkError) {
                mediaBackendUnavailable = true;
                selectedSession = null;
                executor.shutdown();
            }
        }
    }

    public void command(Command command) {
        if (mediaBackendUnavailable || executor.isShutdown()) return;
        executor.execute(() -> {
            try {
                IMediaSession session = selectedSession;
                if (session == null) return;
                switch (command) {
                    case PREVIOUS -> session.previous();
                    case PLAY_PAUSE -> session.playPause();
                    case NEXT -> session.next();
                }
                poll();
            } catch (Throwable e) {
                System.err.println("[ZenithMusic] Music control failed: " + e);
            }
        });
    }

    private static String safe(String value) { return value == null ? "" : value; }
}
