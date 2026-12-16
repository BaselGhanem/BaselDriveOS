package com.baselghanem.driveos;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import java.util.Set;

/** Local-only speech; missing distance audio never becomes an unqualified early instruction. */
final class SpokenTurns {
    private final Context context;
    private final VoiceGuide library;
    private final SpokenTurnGate gate=new SpokenTurnGate();
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final AudioAttributes audio=new AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
    private MediaPlayer player;
    private TextToSpeech tts;
    private boolean ready,closed;
    private TurnCue speaking;
    private String pendingId="";
    private Runnable pendingDirection;
    private int serial;
    private long startUntil=-1;
    private VoiceSlot tripClip;
    void requestTripStart(){if(!library.tripVoiceMuted())startUntil=SystemClock.elapsedRealtime()+8_000;}
    boolean tripVoiceMuted(){return library.tripVoiceMuted();}
    void setTripVoiceMuted(boolean muted){
        library.setTripVoiceMuted(muted);
        if(muted){
            startUntil=-1;
            // Never stop navigation or other audio when only trip clips are muted.
            if(tripClip!=null){tripClip=null;stopPlayer();}
        }
    }
    void arrived(boolean enabled){
        startUntil=-1;
        if(library.tripVoiceMuted())return;
        cancelAudio();
        if(enabled)playMilestone(VoiceSlot.TRIP_ARRIVAL);
    }
    private boolean playMilestone(VoiceSlot slot){
        if(library.tripVoiceMuted()||!library.has(slot))return false;
        tripClip=slot;
        if(play(slot,()->tripClip=null))return true;
        tripClip=null;return false;
    }
    private void offerStart(){
        if(startUntil<0)return;
        if(SystemClock.elapsedRealtime()>=startUntil){startUntil=-1;return;}
        if(player!=null||tts!=null&&tts.isSpeaking())return;
        if(playMilestone(VoiceSlot.TRIP_START))startUntil=-1;
    }
    SpokenTurns(Context context){this.context=context;library=new VoiceGuide(context);}
    void update(boolean active,boolean enabled,TurnCue cue){
        if(!enabled){clear();return;}
        if(tripClip==VoiceSlot.TRIP_ARRIVAL)return;
        if(!active){clear();return;}
        if(tripClip==VoiceSlot.TRIP_START){
            if(cue!=null&&cue.stage()==TurnCue.Stage.NOW)cancelAudio();else return;
        }
        if(cue==null){
            if(speaking!=null)cancelAudio();
            gate.offer(null,false,SystemClock.elapsedRealtime());
            offerStart();return;
        }
        if(speaking!=null&&(speaking.direction!=cue.direction||!speaking.sourceKey.equals(cue.sourceKey)))cancelAudio();
        if(tts==null)prepareFallback();
        VoiceSlot direction=VoiceSlot.maneuver(cue.direction),prefix=VoiceSlot.exactPrefix(cue.metres());
        boolean recorded=library.has(direction);
        boolean prefixRecorded=prefix!=null&&library.has(prefix);
        boolean canSpeakDistance=ready||recorded&&prefixRecorded;
        if(!recorded&&!ready){gate.offer(null,false,SystemClock.elapsedRealtime());offerStart();return;}
        SpokenTurnGate.Prompt prompt=gate.offer(cue,canSpeakDistance,SystemClock.elapsedRealtime());
        if(prompt==SpokenTurnGate.Prompt.NONE){offerStart();return;}
        cancelAudio();
        speaking=cue;
        if(prompt!=SpokenTurnGate.Prompt.APPROACH){sayDirection(direction,cue.label());return;}
        String distance="بعد "+Math.round(cue.metres())+" متر";
        if(prefixRecorded&&recorded&&play(prefix,()->sayDirection(direction,cue.label())))return;
        if(!ready||tts==null)return;
        if(!recorded){speak(distance+"، "+cue.label(),null);return;}
        speak(distance,()->sayDirection(direction,cue.label()));
    }
    private void sayDirection(VoiceSlot direction,String text){
        if(library.has(direction)&&play(direction,null))return;
        if(ready)speak(text,null);
    }
    private boolean play(VoiceSlot slot,Runnable after){
        try{
            MediaPlayer m=new MediaPlayer();player=m;
            m.setAudioAttributes(audio);m.setDataSource(library.file(slot).getAbsolutePath());
            m.setOnPreparedListener(p->{if(player==p)p.start();});
            m.setOnCompletionListener(p->{if(player==p){stopPlayer();if(after!=null)after.run();}});
            m.setOnErrorListener((p,w,e)->{if(player==p){stopPlayer();tripClip=null;}return true;});
            m.prepareAsync();return true;
        }catch(Exception ignored){stopPlayer();return false;}
    }
    private void speak(String text,Runnable after){
        if(!ready||tts==null)return;
        String id="nav-"+(++serial);
        pendingId=after==null?"":id;pendingDirection=after;
        if(tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,id)==TextToSpeech.ERROR){pendingId="";pendingDirection=null;}
    }
    private void prepareFallback(){
        tts=new TextToSpeech(context,status->{
            if(closed||status!=TextToSpeech.SUCCESS||tts==null)return;
            Set<Voice> voices=tts.getVoices();
            if(voices==null)return;
            for(Voice voice:voices)if(!voice.isNetworkConnectionRequired()&&"ar".equals(voice.getLocale().getLanguage())){
                tts.setAudioAttributes(audio);
                ready=tts.setVoice(voice)==TextToSpeech.SUCCESS;break;
            }
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                public void onStart(String id){}
                public void onDone(String id){ui.post(()->finishPrefix(id,true));}
                public void onError(String id){ui.post(()->finishPrefix(id,false));}
            });
        });
    }
    private void finishPrefix(String id,boolean success){
        if(closed||!pendingId.equals(id))return;
        Runnable next=pendingDirection;pendingId="";pendingDirection=null;
        if(success&&next!=null)next.run();
    }
    private void cancelAudio(){
        speaking=null;tripClip=null;pendingId="";pendingDirection=null;stopPlayer();if(tts!=null)tts.stop();
    }
    void suspend(){startUntil=-1;gate.offer(null,false,SystemClock.elapsedRealtime());cancelAudio();}
    void clear(){suspend();gate.reset();}
    void close(){closed=true;clear();if(tts!=null){tts.shutdown();tts=null;}}
    private void stopPlayer(){if(player!=null){player.release();player=null;}}
}
