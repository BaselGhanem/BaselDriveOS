package com.baselghanem.driveos;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.AtomicFile;
import android.util.Base64;
import org.json.JSONObject;

import java.io.*;
import java.security.MessageDigest;

/** Private recordings sent only after existing paired TLS authentication. */
final class VoiceGuide {
    static final int MAX_BYTES=24000;
    private static final int B64_MAX=((MAX_BYTES+2)/3)*4;
    private static final String ASK="VOICE:";
    private final File dir;
    private final SharedPreferences prefs;
    VoiceGuide(Context c) {
        dir=new File(c.getNoBackupFilesDir(),"voice-guide");
        prefs=c.getSharedPreferences("voice_guide",Context.MODE_PRIVATE);
    }
    boolean enabled(){return prefs.getBoolean("enabled",false);}
    void setEnabled(boolean enabled){prefs.edit().putBoolean("enabled",enabled).apply();}
    boolean tripVoiceMuted(){return prefs.getBoolean("trip_voice_muted",false);}
    void setTripVoiceMuted(boolean muted){prefs.edit().putBoolean("trip_voice_muted",muted).apply();}
    File file(VoiceSlot d){return new File(dir,d.name()+".m4a");}
    String revision(VoiceSlot d){
        return file(d).isFile()?prefs.getString("clip."+d.name(),""):"";
    }
    boolean has(VoiceSlot d){return !revision(d).isEmpty();}
    static VoiceSlot requested(String ack) {
        if(ack==null||!ack.startsWith(ASK))return null;
        try{return VoiceSlot.valueOf(ack.substring(ASK.length()));}
        catch(IllegalArgumentException ignored){return null;}
    }
    void remove(VoiceSlot d){
        new AtomicFile(file(d)).delete();
        prefs.edit().remove("clip."+d.name()).apply();
    }
    void clear(){for(VoiceSlot d:VoiceSlot.values())remove(d);}
    void save(VoiceSlot d, byte[] bytes) throws Exception {
        if(!validClip(bytes))throw new IOException("Invalid clip");
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cannot store clip");
        String rev=digest(bytes);
        AtomicFile f=new AtomicFile(file(d));
        FileOutputStream out=f.startWrite();
        try{out.write(bytes);f.finishWrite(out);}
        catch(Exception ex){f.failWrite(out);throw ex;}
        prefs.edit().putString("clip."+d.name(),rev).apply();
    }
    static byte[] read(File f) throws IOException{
        long length=f.length();
        if(length<12||length>MAX_BYTES)throw new IOException("Invalid recording length");
        byte[] b=new byte[(int)length];
        try(DataInputStream in=new DataInputStream(new FileInputStream(f))){
            in.readFully(b);
            if(in.read()!=-1)throw new IOException("Recording changed");
        }
        return b;
    }
    private static boolean validClip(byte[] b){
        return b.length>=12&&b.length<=MAX_BYTES&&b[4]=='f'&&b[5]=='t'&&b[6]=='y'&&b[7]=='p';
    }
    private static String digest(byte[] b)throws Exception{
        byte[] hash=MessageDigest.getInstance("SHA-256").digest(b);
        StringBuilder hex=new StringBuilder(64);
        for(byte v:hash)hex.append(Character.forDigit((v>>4)&15,16)).append(Character.forDigit(v&15,16));
        return hex.toString();
    }
    void addSnapshot(JSONObject data,VoiceSlot wanted)throws Exception {
        JSONObject metadata=new JSONObject();
        boolean enabled=enabled();
        data.put("voiceEnabled",enabled);
        for(VoiceSlot d:VoiceSlot.values()){
            String rev=revision(d);
            if(!rev.isEmpty())metadata.put(d.name(),rev);
        }
        data.put("voiceClips",metadata);
        if(!enabled||wanted==null||!metadata.has(wanted.name()))return;
        try{
            byte[] bytes=read(file(wanted));
            if(validClip(bytes)&&digest(bytes).equals(metadata.optString(wanted.name()))){
                data.put("voiceSlot",wanted.name());
                data.put("voiceClip",Base64.encodeToString(bytes,Base64.NO_WRAP));
            }
        }catch(Exception ignored){/* recording was replaced before this tick */}
    }
    String acceptSnapshot(JSONObject data){
        JSONObject metadata=data.optJSONObject("voiceClips");
        if(metadata==null)return "DONE"; // older Companion
        String slot=data.optString("voiceSlot");
        String encoded=data.optString("voiceClip");
        String next="DONE";
        for(VoiceSlot d:VoiceSlot.values()){
            String rev=metadata.optString(d.name());
            if(rev.isEmpty()){if(has(d))remove(d);continue;}
            if(rev.length()!=64||!rev.matches("[0-9a-f]{64}")||rev.equals(revision(d)))continue;
            if(d.name().equals(slot)&&!encoded.isEmpty()&&encoded.length()<=B64_MAX){
                try{
                    byte[] bytes=Base64.decode(encoded,Base64.NO_WRAP);
                    if(validClip(bytes)&&rev.equals(digest(bytes)))save(d,bytes);
                }catch(Exception ignored){}
            }
            if(data.optBoolean("voiceEnabled")&&next.equals("DONE")&&!rev.equals(revision(d)))next=ASK+d.name();
        }
        return next;
    }
}
