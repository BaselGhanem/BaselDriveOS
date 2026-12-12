package com.baselghanem.driveos;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;
import java.util.function.Supplier;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** A local address hint for an already paired car. The TLS pin still authenticates the session. */
final class PairDiscovery {
    static final int PORT=28474;
    static boolean local(InetAddress a){return a instanceof Inet4Address && a.isSiteLocalAddress();}
    private static byte[] proof(String token, byte[] nonce, byte direction) throws Exception {
        Mac mac=Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(token.getBytes(StandardCharsets.US_ASCII),"HmacSHA256"));
        mac.update("BaselDrive/reconnect/1".getBytes(StandardCharsets.US_ASCII));
        mac.update(direction);
        return mac.doFinal(nonce);
    }
    static byte[] query(String token, byte[] nonce) throws Exception {
        if(nonce.length!=16)throw new IllegalArgumentException("nonce");
        byte[] q=Arrays.copyOf(nonce,48);
        System.arraycopy(proof(token,nonce,(byte)1),0,q,16,32);
        return q;
    }
    static byte[] reply(String token, byte[] query) throws Exception {
        if(token==null||query.length!=48)return null;
        byte[] nonce=Arrays.copyOf(query,16);
        if(!MessageDigest.isEqual(proof(token,nonce,(byte)1),Arrays.copyOfRange(query,16,48)))return null;
        return proof(token,nonce,(byte)2);
    }
    static boolean verify(String token,byte[] nonce,byte[] reply) throws Exception {
        return MessageDigest.isEqual(proof(token,nonce,(byte)2),reply);
    }
    static InetAddress find(String token) throws Exception {
        byte[] nonce=new byte[16];new SecureRandom().nextBytes(nonce);
        byte[] q=query(token,nonce);
        Set<InetAddress> targets=new LinkedHashSet<>();
        for(NetworkInterface iface:Collections.list(NetworkInterface.getNetworkInterfaces())){
            if(!iface.isUp()||iface.isLoopback())continue;
            for(InterfaceAddress a:iface.getInterfaceAddresses())
                if(local(a.getAddress())&&a.getBroadcast()!=null)targets.add(a.getBroadcast());
        }
        targets.add(InetAddress.getByName("255.255.255.255"));
        try(DatagramSocket s=new DatagramSocket()){
            s.setBroadcast(true);
            for(InetAddress a:targets)
                try{s.send(new DatagramPacket(q,q.length,a,PORT));}catch(IOException ignored){}
            long deadline=System.nanoTime()+850_000_000L;
            byte[] b=new byte[64];
            while(System.nanoTime()<deadline){
                s.setSoTimeout(Math.max(1,(int)((deadline-System.nanoTime())/1_000_000L)));
                DatagramPacket p=new DatagramPacket(b,b.length);
                try{s.receive(p);}catch(SocketTimeoutException timeout){break;}
                if(local(p.getAddress())&&p.getPort()==PORT&&p.getLength()==32&&verify(token,nonce,Arrays.copyOf(b,32)))
                    return p.getAddress();
            }
        }
        return null;
    }
    static DatagramSocket responder(Supplier<String> token) throws IOException {
        DatagramSocket s=new DatagramSocket(PORT);
        Thread worker=new Thread(()->{
            byte[] b=new byte[64];
            while(!s.isClosed()){
                try{
                    DatagramPacket p=new DatagramPacket(b,b.length);
                    s.receive(p);
                    if(p.getLength()!=48||!local(p.getAddress()))continue;
                    byte[] response=reply(token.get(),Arrays.copyOf(b,48));
                    if(response!=null)s.send(new DatagramPacket(response,response.length,p.getSocketAddress()));
                }catch(Exception ignored){if(s.isClosed())break;}
            }
        },"drive-pair-discovery");
        worker.setDaemon(true);worker.start();
        return s;
    }
}
