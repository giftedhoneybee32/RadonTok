package cat.narezany.margyt;

import java.util.ArrayDeque;

final class PartyTail {
    static final float GAP = 44f;
    private final ArrayDeque<PartyVec> trail = new ArrayDeque<>();
    private float length;
    final String who;
    PartyVec at;
    String face;
    float walk;
    boolean moves;

    PartyTail(String who, PartyVec from, PartyVec leader, String face) {
        this.who = who;
        this.face = face;
        at = from.copy();
        trail.addLast(at.copy());
        trail.addLast(leader.copy());
        length = at.dist(leader);
    }

    void still() {
        moves = false;
        walk = 0f;
    }

    void follow(PartyVec leader, float dt) {
        float went = leader.dist(trail.peekLast());
        if (went > 0.01f) {
            trail.addLast(leader.copy());
            length += went;
        }
        PartyVec was = at;
        while (length > GAP && trail.size() > 1) {
            PartyVec from = trail.pollFirst(), to = trail.peekFirst();
            float part = from.dist(to), extra = length - GAP;
            if (part <= extra) {
                length -= part;
                at = to.copy();
            } else {
                at = from.lerp(to, extra / part);
                trail.addFirst(at.copy());
                length = GAP;
            }
        }
        float dx = at.x - was.x, dy = at.y - was.y;
        moves = Math.abs(dx) + Math.abs(dy) > 0.05f;
        if (!moves) {
            walk = 0f;
            return;
        }
        walk += dt;
        if (Math.abs(dx) > Math.abs(dy) * 1.2f) face = dx > 0 ? "right" : "left";
        else if (Math.abs(dy) > Math.abs(dx) * 1.2f) face = dy > 0 ? "down" : "up";
    }
}
