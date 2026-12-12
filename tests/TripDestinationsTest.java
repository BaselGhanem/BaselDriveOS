package com.baselghanem.driveos;

public final class TripDestinationsTest {
    private static void check(boolean yes){if(!yes)throw new AssertionError();}
    private static void address(String src,String value){check(value.equals(DestinationText.parse(src)));}
    public static void main(String[] args){
        TripGate t=new TripGate();
        check(!t.observe(true,0)&&t.active());
        t.lost();
        check(!t.observe(true,10_000)&&t.active());
        check(!t.observe(false,12_500)&&t.active());
        check(!t.observe(true,15_000)&&t.active());
        check(!t.observe(false,17_500)&&t.active());
        check(!t.observe(false,25_000)&&t.active());
        check(!t.observe(false,39_501)&&!t.active());
        check(t.observe(true,40_000));
        check(!t.observe(true,45_000));
        TripGate ready=new TripGate();
        check(!ready.observe(false,0)&&!ready.active());
        check(ready.observe(true,2500)&&ready.active());
        address("St 25, Amman","St 25, Amman");
        address("31.95, 35.91","31.95,35.91");
        address("105, 35","");
        address("Home","");
        address("https://www.google.com/maps/search/?api=1&query=31.95%2C35.91","31.95,35.91");
        address("https://www.google.com/maps/dir/?api=1&destination=Aqaba","Aqaba");
        address("https://www.google.com/maps/place/Some+Place/data=!3d31.95!4d35.91!16sExample","31.95,35.91");
        address("https://www.google.com/maps/@31.95,35.91,16z","");
        address("https://maps.app.goo.gl/example","");
        address("https://www.google.com.evil.invalid/maps?q=31.95,35.91","");
        System.out.println("PASS: trip start, reconnect deduplication, idle transition, destination validation");
    }
}
