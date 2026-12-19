package com.baselghanem.driveos;

public final class RetainedPairingTest {
    private static String code(String ip){return ip+":"+new String(new char[64]).replace('\0','a')+":"+new String(new char[32]).replace('\0','b');}
    private static void eq(Object expected,Object actual){if(!java.util.Objects.equals(expected,actual))throw new AssertionError("Unexpected reconnect result");}
    public static void main(String[] args){
        String saved=code("192.168.43.2"),active=code("192.168.19.8");
        eq(saved,RetainedPairing.candidate(null,null,saved,false));
        eq(active,RetainedPairing.candidate(null,active,saved,false));
        eq(null,RetainedPairing.candidate(null,null,saved,true));
        eq(null,RetainedPairing.candidate(null,saved,saved,true));
        eq(active,RetainedPairing.candidate(active,saved,saved,true));
        eq(null,RetainedPairing.candidate("invalid",active,saved,false));
        eq(null,RetainedPairing.candidate(null,null,null,false));
        eq(true,RetainedPairing.pauseAction("pause"));
        eq(true,RetainedPairing.pauseAction("stop"));
        eq(false,RetainedPairing.pauseAction(null));
        System.out.println("Retained pairing: trusted resume, active address and explicit pause passed");
    }
}
