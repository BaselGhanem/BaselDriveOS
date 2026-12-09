package com.baselghanem.driveos;

import java.io.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.security.*;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.text.SimpleDateFormat;
import java.util.*;
import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;

/** Pinned car identity, stored in an app-private no-backup file for reconnect. */
final class SessionIdentity {
    final KeyManager[] managers;
    final X509Certificate certificate;
    private SessionIdentity(KeyManager[] managers, X509Certificate certificate) {
        this.managers=managers;this.certificate=certificate;
    }
    static SessionIdentity open(File file,boolean paired) throws Exception {
        if(paired)try(DataInputStream in=new DataInputStream(new FileInputStream(file))){
            int size=in.readUnsignedShort();if(size<1||size>8192)throw new IOException("Invalid private key");
            byte[] encoded=new byte[size];in.readFully(encoded);
            PrivateKey key=KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(encoded));
            Arrays.fill(encoded,(byte)0);
            X509Certificate cert=(X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(in);
            return with(key,cert);
        }
        return create(file);
    }
    static SessionIdentity create(File file) throws Exception {
        KeyPairGenerator generator=KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048,new SecureRandom());
        KeyPair pair=generator.generateKeyPair();
        byte[] algorithm=seq(new byte[]{6,9,42,(byte)134,72,(byte)134,(byte)247,13,1,1,11},new byte[]{5,0});
        byte[] name=seq(der(0x31,seq(new byte[]{6,3,85,4,3},der(0x0c,"BASEL DRIVE OS".getBytes("UTF-8")))));
        long now=System.currentTimeMillis();
        byte[] validity=seq(time(now-86400000L),time(now+315360000000L));
        byte[] serial=new byte[16];new SecureRandom().nextBytes(serial);serial[0]&=0x7f;serial[0]|=1;
        byte[] tbs=seq(der(2,new BigInteger(1,serial).toByteArray()),algorithm,name,validity,name,pair.getPublic().getEncoded());
        Signature sig=Signature.getInstance("SHA256withRSA");sig.initSign(pair.getPrivate());sig.update(tbs);
        byte[] signed=sig.sign(),bits=new byte[signed.length+1];System.arraycopy(signed,0,bits,1,signed.length);
        byte[] encoded=seq(tbs,algorithm,der(3,bits));
        X509Certificate cert=(X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(encoded));
        cert.verify(pair.getPublic());cert.checkValidity();
        byte[] privateKey=pair.getPrivate().getEncoded();
        android.util.AtomicFile output=new android.util.AtomicFile(file);
        FileOutputStream stream=output.startWrite();
        try{
            DataOutputStream out=new DataOutputStream(stream);
            out.writeShort(privateKey.length);out.write(privateKey);out.write(cert.getEncoded());out.flush();
            output.finishWrite(stream);
        }catch(Exception e){output.failWrite(stream);throw e;}
        finally{Arrays.fill(privateKey,(byte)0);}
        return with(pair.getPrivate(),cert);
    }
    private static SessionIdentity with(PrivateKey privateKey,X509Certificate cert)throws Exception{
        char[] pass=new char[32];byte[] random=new byte[32];new SecureRandom().nextBytes(random);for(int i=0;i<32;i++)pass[i]=(char)('a'+(random[i]&15));
        KeyStore store=KeyStore.getInstance(KeyStore.getDefaultType());store.load(null,pass);
        store.setKeyEntry("session",privateKey,pass,new java.security.cert.Certificate[]{cert});
        KeyManagerFactory km=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());km.init(store,pass);
        Arrays.fill(pass,'\0');Arrays.fill(random,(byte)0);
        return new SessionIdentity(km.getKeyManagers(),cert);
    }
    private static byte[] time(long ms)throws Exception {
        SimpleDateFormat fmt=new SimpleDateFormat("yyMMddHHmmss'Z'",Locale.US);fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        return der(0x17,fmt.format(new Date(ms)).getBytes("US-ASCII"));
    }
    private static byte[] seq(byte[]... fields){ByteArrayOutputStream bytes=new ByteArrayOutputStream();for(byte[] f:fields)bytes.write(f,0,f.length);return der(0x30,bytes.toByteArray());}
    private static byte[] der(int tag, byte[] content){ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(tag);int n=content.length;if(n<128)out.write(n);else{int count=0;for(int t=n;t>0;t>>>=8)count++;out.write(0x80|count);for(int i=count-1;i>=0;i--)out.write((n>>>(i*8))&255);}out.write(content,0,n);return out.toByteArray();}
}
