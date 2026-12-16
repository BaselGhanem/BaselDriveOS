package com.baselghanem.driveos;

/** Release acknowledgment depends on the installed version, not a server date or uptime. */
final class ReleaseNotes {
    static String key(String version) { return "seen_" + version; }
    static boolean eligible(boolean seen, String notes, boolean active, boolean safe) {
        return !seen && notes != null && !notes.trim().isEmpty() && active && safe;
    }
    static boolean carSafe(boolean linked, boolean navigating, SpeedHold.Reading speed) {
        return linked && !navigating && speed.state == SpeedHold.State.STOPPED;
    }
}
