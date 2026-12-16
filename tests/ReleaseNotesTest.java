package com.baselghanem.driveos;

import java.util.HashSet;

public final class ReleaseNotesTest {
    public static void main(String[] args) {
        HashSet<String> seen = new HashSet<>();
        String old = ReleaseNotes.key("0.5.23-test"), next = ReleaseNotes.key("0.5.24-test");
        seen.add(old);
        assert ReleaseNotes.eligible(seen.contains(next),"تحديث",true,true); // delayed opening
        assert !ReleaseNotes.eligible(seen.contains(next),"تحديث",true,false); // don't acknowledge
        assert ReleaseNotes.eligible(seen.contains(next),"تحديث",true,true); // later resumed
        assert !ReleaseNotes.eligible(false,null,true,true); // no stale release notes
        seen.add(next);
        assert !ReleaseNotes.eligible(seen.contains(next),"تحديث",true,true); // acknowledged
        SpeedHold speed = new SpeedHold();
        assert !ReleaseNotes.carSafe(true,false,speed.at(5000));
        speed.packet(0,0,5000);
        assert ReleaseNotes.carSafe(true,false,speed.at(5000));
        assert !ReleaseNotes.carSafe(true,true,speed.at(5000));
        assert !ReleaseNotes.carSafe(false,false,speed.at(5000));
        assert !ReleaseNotes.carSafe(true,false,speed.at(9001));
        speed.packet(12,0,9500);
        assert !ReleaseNotes.carSafe(true,false,speed.at(9500));
    }
}
