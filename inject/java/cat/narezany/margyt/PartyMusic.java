package cat.narezany.margyt;

import android.media.MediaPlayer;

import java.util.ArrayList;
import java.util.List;

final class PartyMusic {
    private static final class Track {
        String name;
        int loop;
        MediaPlayer now, next;
        float gain, want, rate;
        boolean dead;
    }

    private final List<Track> tracks = new ArrayList<>();
    private Track cur;
    private String name = "";
    private boolean paused;
    float master = 0.45f;

    void play(String n, float fade) {
        if (n.equals(name)) return;
        name = n;
        if (cur != null) {
            if (fade > 0f) {
                cur.want = 0f;
                cur.rate = 1f / fade;
                cur.dead = true;
            } else {
                drop(cur);
                tracks.remove(cur);
            }
            cur = null;
        }
        if (n.isEmpty()) return;
        try {
            Track t = new Track();
            t.name = n;
            Integer at = PartyTale.LOOPS.get(n);
            t.loop = at == null ? 0 : at;
            t.gain = fade > 0f ? 0f : 1f;
            t.want = 1f;
            t.rate = fade > 0f ? 1.25f / fade : 100f;
            t.now = make(n, 0);
            if (t.loop == 0) t.now.setLooping(true);
            else chain(t);
            tracks.add(t);
            cur = t;
            volume(t);
            if (!paused) t.now.start();
        } catch (Throwable error) {
            PartyTale.note("music " + n + ": " + error);
        }
    }

    private MediaPlayer make(String n, int at) throws Exception {
        MediaPlayer p = new MediaPlayer();
        PartyTale.music(p, n);
        p.prepare();
        if (at > 0) p.seekTo(at);
        return p;
    }

    private void chain(Track t) throws Exception {
        t.next = make(t.name, t.loop);
        t.now.setNextMediaPlayer(t.next);
        t.now.setOnCompletionListener(done -> {
            if (t.now != done || t.next == null) return;
            t.now = t.next;
            t.next = null;
            try {
                done.release();
                chain(t);
                volume(t);
            } catch (Throwable error) {
                PartyTale.note("loop " + t.name + ": " + error);
            }
        });
    }

    void update(float dt) {
        for (int i = tracks.size() - 1; i >= 0; i--) {
            Track t = tracks.get(i);
            if (t.gain != t.want) {
                t.gain = t.gain < t.want ? Math.min(t.want, t.gain + t.rate * dt) : Math.max(t.want, t.gain - t.rate * dt);
                volume(t);
            }
            if (t.dead && t.gain <= 0f) {
                drop(t);
                tracks.remove(i);
            }
        }
    }

    void refresh() { for (Track t : tracks) volume(t); }

    private void volume(Track t) {
        float v = Math.max(0f, Math.min(1f, master * t.gain));
        try {
            t.now.setVolume(v, v);
            if (t.next != null) t.next.setVolume(v, v);
        } catch (Throwable ignored) {
        }
    }

    void pause() {
        paused = true;
        for (Track t : tracks) {
            try {
                if (t.now.isPlaying()) t.now.pause();
            } catch (Throwable ignored) {
            }
        }
    }

    void resume() {
        paused = false;
        for (Track t : tracks) {
            try {
                t.now.start();
            } catch (Throwable ignored) {
            }
        }
    }

    void release() {
        for (Track t : tracks) drop(t);
        tracks.clear();
        cur = null;
        name = "";
    }

    private static void drop(Track t) {
        MediaPlayer[] both = {t.now, t.next};
        t.now = null;
        t.next = null;
        for (MediaPlayer p : both) {
            if (p == null) continue;
            try {
                p.release();
            } catch (Throwable ignored) {
            }
        }
    }
}
