package com.baselghanem.driveos;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import java.util.Set;

/** Talks only for fresh current maneuvers; no remote or network TTS. */
final class SpokenTurns {
    private final Context context;
    private final VoiceGuide library;
    private final SpokenTurnGate gate=new SpokenTurnGate();
    private final AudioAttributes audio=new AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
    private MediaPlayer player;
    private TextToSpeech tts;
    private boolean ready,closed;

    SpokenTurns(Context context){this.context=context;library=new VoiceGuide(context);}
    void update(boolean active,boolean enabled,TurnCue cue){
        if(!active){clear();return;}
        if(!enabled||cue==null){suspend();return;}
        if(tts==null)prepareFallback();
        if(!gate.offer(cue,SystemClock.elapsedRealtime()))return;
        stopPlayer();
        if(tts!=null)tts.stop();
        if(library.has(cue.direction)){
            try{
                MediaPlayer m=new MediaPlayer();
                player=m;
                m.setAudioAttributes(audio);
                m.setDataSource(library.file(cue.direction).getAbsolutePath());
                m.setOnPreparedListener(p->{if(player==p)p.start();});
                m.setOnCompletionListener(p->{if(player==p)stopPlayer();});
                m.setOnErrorListener((p,what,extra)->{if(player==p)stopPlayer();return true;});
                m.prepareAsync();return;
            }catch(Exception ignored){stopPlayer();}
        }
        if(ready&&tts!=null)tts.speak(cue.label(),TextToSpeech.QUEUE_FLUSH,null,"nav-"+SystemClock.elapsedRealtime());
    }
    private void prepareFallback(){
        tts=new TextToSpeech(context,status->{
            if(closed||status!=TextToSpeech.SUCCESS||tts==null)return;
            Set<Voice> voices=tts.getVoices();
            if(voices==null)return;
            for(Voice v:voices)if(!v.isNetworkConnectionRequired()&&"ar".equals(v.getLocale().getLanguage())){
                tts.setAudioAttributes(audio);
                ready=tts.setVoice(v)==TextToSpeech.SUCCESS;break;
            }
        });
    }
    void suspend(){gate.offer(null,SystemClock.elapsedRealtime());stopPlayer();if(tts!=null)tts.stop();}
    void clear(){suspend();gate.reset();}
    void close(){closed=true;clear();if(tts!=null){tts.shutdown();tts=null;}}
    private void stopPlayer(){if(player!=null){player.release();player=null;}}
}
