package com.baselghanem.driveos;

import java.net.InetAddress;
import java.util.Arrays;

public final class PairDiscoveryTest {
    public static void main(String[] args) throws Exception {
        String token="00112233445566778899aabbccddeeff";
        byte[] nonce=new byte[16];
        byte[] q=PairDiscovery.query(token,nonce);
        byte[] r=PairDiscovery.reply(token,q);
        if(r==null||!PairDiscovery.verify(token,nonce,r))throw new AssertionError("paired car");
        if(r.length>=q.length)throw new AssertionError("response amplification");
        if(PairDiscovery.reply(null,q)!=null||PairDiscovery.reply("another-key",q)!=null)throw new AssertionError("unpaired car");
        if(PairDiscovery.reply(token,Arrays.copyOf(q,47))!=null)throw new AssertionError("truncation");
        nonce[0]=1;
        if(PairDiscovery.verify(token,nonce,r))throw new AssertionError("old answer");
        r[0]^=1;
        if(PairDiscovery.verify(token,new byte[16],r))throw new AssertionError("tampered answer");
        if(!PairDiscovery.local(InetAddress.getByName("192.168.50.214"))||
           PairDiscovery.local(InetAddress.getByName("8.8.8.8")))throw new AssertionError("private IPv4 only");
        System.out.println("Pair discovery authentication and freshness passed");
    }
}
