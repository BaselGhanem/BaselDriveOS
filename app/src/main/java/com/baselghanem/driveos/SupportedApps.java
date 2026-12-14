package com.baselghanem.driveos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

/** The menu exposes only registered integrations with a working launch action, never app inventory. */
final class SupportedApps {
    private final List<Entry> integrations=new ArrayList<>();
    void add(String title,BooleanSupplier ready,Runnable launch){
        if(title==null||title.trim().isEmpty()||ready==null||launch==null)throw new IllegalArgumentException("Integration");
        integrations.add(new Entry(title,ready,launch));
    }
    List<Entry> available(){
        List<Entry> result=new ArrayList<>();
        for(Entry entry:integrations)try {
            if(entry.ready.getAsBoolean())result.add(entry);
        } catch(RuntimeException unavailable){ /* Drop only this unavailable integration. */ }
        return Collections.unmodifiableList(result);
    }
    static final class Entry {
        final String title;
        final BooleanSupplier ready;
        final Runnable launch;
        Entry(String title,BooleanSupplier ready,Runnable launch){this.title=title;this.ready=ready;this.launch=launch;}
    }
}
