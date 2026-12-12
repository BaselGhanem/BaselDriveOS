package dev.basel.rearcheck;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.Camera;
import android.hardware.camera2.*;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.hardware.usb.*;
import android.media.MediaRecorder;
import android.os.*;
import android.provider.MediaStore;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

@SuppressWarnings("deprecation")
public final class Main extends Activity {
    final Handler ui = new Handler(Looper.getMainLooper());
    final List<Choice> choices = new ArrayList<>();
    TextView note, summary;
    Button photo, video, open;
    Spinner pick;
    TextureView preview;
    CameraManager mgr;
    CameraDevice modern;
    CameraCaptureSession session;
    Camera legacy;
    Surface display;
    MediaRecorder recorder;
    File currentVideo, exportFile;
    boolean parked, active, recording, ready, switching, frameSeen;
    int generation, sessionGeneration;
    Choice opened;
    Size recordSize;
    StringBuilder log = new StringBuilder();
    int accent=Color.rgb(35,169,164);

    static final class Choice {
        final boolean old; final String id, lens;
        Choice(boolean old,String id,String lens){this.old=old;this.id=id;this.lens=lens;}
        public String toString(){return (old?"Legacy":"Camera2")+" #"+id+"  ·  "+lens;}
    }
    int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    TextView label(String t,int size,int color){TextView x=new TextView(this);x.setText(t);x.setTextSize(size);x.setTextColor(color);return x;}
    Button button(LinearLayout p,String t,Runnable r){Button b=new Button(this);b.setAllCaps(false);b.setText(t);b.setMinHeight(dp(46));b.setOnClickListener(v->r.run());p.addView(b,new LinearLayout.LayoutParams(-1,-2));return b;}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        mgr=(CameraManager)getSystemService(CAMERA_SERVICE);
        LinearLayout root=new LinearLayout(this);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setBackgroundColor(0xff10191e);root.setPadding(dp(9),dp(8),dp(9),dp(8));
        LinearLayout screen=col();screen.setPadding(dp(7),0,dp(7),0);
        TextView title=label("Basel Camera Lab  ·  فحص الكاميرا الخلفية",19,0xffd8f7f4);screen.addView(title);
        preview=new TextureView(this);screen.addView(preview,new LinearLayout.LayoutParams(-1,0,1f));
        note=label("اختبار والسيارة واقفة فقط.",14,Color.WHITE);note.setMinHeight(dp(38));screen.addView(note);
        root.addView(screen,new LinearLayout.LayoutParams(0,-1,1f));
        ScrollView sc=new ScrollView(this);LinearLayout controls=col();sc.addView(controls);
        root.addView(sc,new LinearLayout.LayoutParams(Math.max(dp(174),getResources().getDisplayMetrics().widthPixels*32/100),-1));
        CheckBox safe=new CheckBox(this);safe.setText("السيارة واقفة");safe.setOnCheckedChangeListener((v,on)->{parked=on;if(!on)closeCamera(true);buttons();});controls.addView(safe);
        button(controls,"١ · فحص الكاميرات",this::scan);
        pick=new Spinner(this,Spinner.MODE_DIALOG);pick.setContentDescription("اختيار كاميرا");controls.addView(pick,new LinearLayout.LayoutParams(-1,dp(48)));
        open=button(controls,"٢ · افتح المعاينة",this::openChoice);
        photo=button(controls,"٣ · صورة من المعاينة",this::snapshot);
        video=button(controls,"٤ · تسجيل فيديو",this::toggleVideo);
        button(controls,"اغلاق المعاينة",()->{closeCamera(true);line("تم اغلاق المعاينة.");});
        button(controls,"خيارات فحص اضافية",this::extras);
        button(controls,"انسخ نتيجة الفحص",()->{android.content.ClipboardManager c=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);c.setPrimaryClip(ClipData.newPlainText("Camera lab",log.toString()));Toast.makeText(this,"تم النسخ",Toast.LENGTH_SHORT).show();});
        summary=label("",13,0xffa9cacb);controls.addView(summary);
        setContentView(root);
        preview.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
            public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h){buttons();}
            public boolean onSurfaceTextureDestroyed(SurfaceTexture t){closeCamera(true);return true;}
            public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h){}
            public void onSurfaceTextureUpdated(SurfaceTexture t){if(!frameSeen&&opened!=null&&ready){frameSeen=true;line("استلمنا صورة على "+opened+". تاكد انها الكاميرا الخلفية.");buttons();}}
        });
        line("Build 0.1.0 · Android API "+Build.VERSION.SDK_INT+" · "+Build.MANUFACTURER+" "+Build.MODEL);
        buttons();
    }
    void line(String s){note.setText(s);if(log.length()>10000)log.delete(0,3000);log.append(s).append('\n');summary.setText(log.toString());}
    void buttons(){
        if(open==null)return;
        pick.setEnabled(!recording&&!switching);
        open.setEnabled(parked&&active&&!recording&&!switching&&preview.isAvailable()&&!choices.isEmpty());
        photo.setEnabled(active&&parked&&ready&&frameSeen&&!recording&&!switching);
        video.setEnabled(parked&&active&&!switching&&(recording||(ready&&frameSeen&&recordSize!=null)));
        video.setText(recording?"ايقاف وحفظ الفيديو":"٤ · تسجيل فيديو");
    }
    boolean hasCamera(){return Build.VERSION.SDK_INT<23||checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED;}
    static String face(Integer f){return f==null?"غير معروف":f==CameraCharacteristics.LENS_FACING_BACK?"خلفية":f==CameraCharacteristics.LENS_FACING_FRONT?"امامية":f==CameraCharacteristics.LENS_FACING_EXTERNAL?"خارجية":"غير معروف";}
    void scan(){
        if(!parked){line("اكد ان السيارة واقفة قبل فحص الكاميرات.");return;}
        if(!hasCamera()){requestPermissions(new String[]{Manifest.permission.CAMERA},21);return;}
        closeCamera(true);choices.clear();
        try{for(String id:mgr.getCameraIdList()){CameraCharacteristics c=mgr.getCameraCharacteristics(id);choices.add(new Choice(false,id,face(c.get(CameraCharacteristics.LENS_FACING))));}}catch(Exception e){line("Camera2: "+reason(e));}
        try{for(int i=0;i<Camera.getNumberOfCameras();i++){Camera.CameraInfo info=new Camera.CameraInfo();Camera.getCameraInfo(i,info);choices.add(new Choice(true,""+i,info.facing==1?"امامية":"خلفية حسب النظام"));}}catch(Exception e){line("Legacy: "+reason(e));}
        ArrayAdapter<Choice> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,choices);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);pick.setAdapter(adapter);
        line(choices.isEmpty()?"اندرويد ما عرض اي كاميرا لتطبيق عادي. جرّب خيارات الفحص الاضافية.":"المسارات المتاحة: "+choices.size()+" (الكاميرا نفسها ممكن تظهر مرتين).");
        for(Choice x:choices)line(x.toString());
        if(!choices.isEmpty())note.setText("اختار كاميرا وافتح المعاينة. العدد: "+choices.size());buttons();
    }
    @Override public void onRequestPermissionsResult(int req,String[] p,int[] g){super.onRequestPermissionsResult(req,p,g);if(req==21){if(hasCamera()&&active&&parked)scan();else line(hasCamera()?"اضغط فحص الكاميرات.":"اذن الكاميرا غير ممنوح.");}}
    String reason(Exception e){return e.getClass().getSimpleName()+(e instanceof CameraAccessException?" ("+((CameraAccessException)e).getReason()+")":"");}
    static Size choose(Size[] sizes){
        if(sizes==null||sizes.length==0)return null;Size best=null;
        for(Size s:sizes)if(s.getWidth()>=320&&s.getHeight()>=240&&s.getWidth()<=1280&&s.getHeight()<=720&&(best==null||(long)s.getWidth()*s.getHeight()>(long)best.getWidth()*best.getHeight()))best=s;
        if(best!=null)return best;
        for(Size s:sizes)if(best==null||(long)s.getWidth()*s.getHeight()<(long)best.getWidth()*best.getHeight())best=s;return best;
    }
    void openChoice(){
        if(!parked||!active||!preview.isAvailable()||pick.getSelectedItem()==null||!hasCamera())return;
        Choice x=(Choice)pick.getSelectedItem();
        closeCamera(true);opened=x;switching=true;buttons();
        int g=generation;line("عم نفتح "+x+" …");
        ui.postDelayed(()->{if(g==generation&&!frameSeen){line(ready?"المعاينة مفتوحة لكن ما وصل فريم.":"ما فتح المسار خلال 7 ثواني.");closeCamera(false);}},7000);
        try{
            if(x.old){
                legacy=Camera.open(Integer.parseInt(x.id)); Camera.Parameters p=legacy.getParameters();
                Camera.Size current=p.getPreviewSize(); 
                List<Camera.Size> list=p.getSupportedVideoSizes();if(list==null)list=p.getSupportedPreviewSizes();
                if(list!=null){List<Size> sizes=new ArrayList<>();for(Camera.Size v:list)sizes.add(new Size(v.width,v.height));recordSize=choose(sizes.toArray(new Size[0]));}
                preview.getSurfaceTexture().setDefaultBufferSize(current.width,current.height);
                legacy.setPreviewTexture(preview.getSurfaceTexture());legacy.startPreview();switching=false;ready=true;buttons();
            }else{
                StreamConfigurationMap map=mgr.getCameraCharacteristics(x.id).get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
                if(map==null)throw new IllegalStateException();
                Size size=choose(map.getOutputSizes(SurfaceTexture.class));if(size==null)throw new IllegalStateException();
                recordSize=choose(map.getOutputSizes(MediaRecorder.class));
                preview.getSurfaceTexture().setDefaultBufferSize(size.getWidth(),size.getHeight());
                display=new Surface(preview.getSurfaceTexture());
                mgr.openCamera(x.id,new CameraDevice.StateCallback(){
                    public void onOpened(CameraDevice c){if(g!=generation||!active||!parked){c.close();return;} modern=c;configure(null);}
                    public void onDisconnected(CameraDevice c){c.close();if(g==generation){closeCamera(false);line("الكاميرا انفصلت.");}}
                    public void onError(CameraDevice c,int err){c.close();if(g==generation){closeCamera(false);line("Camera2 ما فتح. الرمز: "+err);}}
                },ui);
            }
        }catch(Exception e){closeCamera(false);line("تعذر فتح "+x+" · "+reason(e));}
    }
    void configure(MediaRecorder forVideo){
        int g=generation, s=++sessionGeneration; CameraDevice device=modern;
        if(session!=null){session.close();session=null;}
        try{
            CaptureRequest.Builder req=device.createCaptureRequest(forVideo==null?CameraDevice.TEMPLATE_PREVIEW:CameraDevice.TEMPLATE_RECORD);
            List<Surface> dest=new ArrayList<>();dest.add(display);req.addTarget(display);
            if(forVideo!=null){Surface v=forVideo.getSurface();dest.add(v);req.addTarget(v);}
            device.createCaptureSession(dest,new CameraCaptureSession.StateCallback(){
                public void onConfigured(CameraCaptureSession c){
                    if(g!=generation||s!=sessionGeneration||device!=modern){c.close();return;}
                    session=c;
                    try{c.setRepeatingRequest(req.build(),null,ui);
                        if(forVideo!=null){forVideo.start();recording=true;line("عم يسجل فيديو بدون صوت.");}
                        ready=true;switching=false;buttons();
                    }catch(Exception e){failure(forVideo,"المعاينة او التسجيل فشل: "+reason(e));}
                }
                public void onConfigureFailed(CameraCaptureSession c){c.close();if(g==generation&&s==sessionGeneration)failure(forVideo,"الشاشة رفضت إعدادات المسار.");}
            },ui);
        }catch(Exception e){failure(forVideo,reason(e));}
    }
    void failure(MediaRecorder v,String msg){if(v!=null){finishVideo(false);if(modern!=null)configure(null);}else closeCamera(false);line(msg);}
    void snapshot(){
        if(!parked||!active||!ready||!frameSeen||recording)return;
        Bitmap b=preview.getBitmap();if(b==null){line("ما في صورة للالتقاط.");return;}
        File f=null;
        try{f=mediaFile("jpg");try(FileOutputStream out=new FileOutputStream(f)){if(!b.compress(Bitmap.CompressFormat.JPEG,90,out))throw new IOException();}
            publish(f,false);
        }catch(Exception e){if(f!=null)f.delete();line("تعذر حفظ الصورة.");}finally{b.recycle();}
    }
    File mediaFile(String type)throws IOException{
        File folder=new File(getFilesDir(),"captures");if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException();
        return File.createTempFile("BaselCam-", "."+type,folder);
    }
    void publish(File f,boolean movie){
        if(Build.VERSION.SDK_INT>=29){
            android.net.Uri uri=null;
            try{
                ContentValues v=new ContentValues();v.put("_display_name",f.getName());v.put("mime_type",movie?"video/mp4":"image/jpeg");v.put("relative_path",(movie?"Movies":"Pictures")+"/BaselCameraLab");v.put("is_pending",1);
                uri=getContentResolver().insert(movie?MediaStore.Video.Media.EXTERNAL_CONTENT_URI:MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
                if(uri==null)throw new IOException();
                try(InputStream in=new FileInputStream(f);OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();byte[] buf=new byte[65536];for(int n;(n=in.read(buf))!=-1;)out.write(buf,0,n);}
                v.clear();v.put("is_pending",0);getContentResolver().update(uri,v,null,null);f.delete();line("انحفظ "+(movie?"الفيديو":"الصورة")+" بالمعرض > BaselCameraLab.");return;
            }catch(Exception e){if(uri!=null)try{getContentResolver().delete(uri,null,null);}catch(Exception ignored){}}
        }
        line("انحفظ محليا داخل التطبيق: "+f.getName());
    }
    void toggleVideo(){
        if(!parked||!active||switching)return;
        if(recording){
            boolean old=legacy!=null;finishVideo(true);
            if(old)openChoice();else if(modern!=null){switching=true;configure(null);}
            buttons();return;
        }
        if(!ready||!frameSeen||recordSize==null)return;
        switching=true;buttons();
        try{
            int g=generation;
            currentVideo=mediaFile("mp4");recorder=new MediaRecorder();
            if(legacy!=null){legacy.unlock();recorder.setCamera(legacy);recorder.setVideoSource(MediaRecorder.VideoSource.CAMERA);}
            else recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
            recorder.setVideoEncodingBitRate(1800000);recorder.setVideoSize(recordSize.getWidth(),recordSize.getHeight());
            recorder.setMaxDuration(30000);recorder.setMaxFileSize(12000000);recorder.setOutputFile(currentVideo.getAbsolutePath());
            recorder.setOnInfoListener((r,w,e)->{if(g==generation&&r==recorder&&recording&&(w==MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED||w==MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED))toggleVideo();});
            recorder.setOnErrorListener((r,w,e)->{if(r==recorder){closeCamera(false);line("التسجيل فشل: "+w);}});
            recorder.prepare();
            if(legacy!=null){recorder.start();recording=true;switching=false;line("عم يسجل فيديو بدون صوت.");buttons();}
            else configure(recorder);
        }catch(Exception e){closeCamera(false);line("التسجيل مش متاح بهالمسار: "+reason(e));}
    }
    void finishVideo(boolean keep){
        MediaRecorder rr=recorder;File f=currentVideo;boolean started=recording,good=false;
        recorder=null;currentVideo=null;recording=false;
        if(rr!=null){if(started)try{rr.stop();good=true;}catch(Exception ignored){}try{rr.release();}catch(Exception ignored){}}
        if(f!=null){if(good&&keep&&f.length()>0)publish(f,true);else{f.delete();if(started&&keep)line("الفيديو قصير او فشل الحفظ. جرب اكثر من ثانية.");}}
    }
    void closeCamera(boolean keep){
        generation++;sessionGeneration++;ready=false;frameSeen=false;switching=false;
        finishVideo(keep);
        if(session!=null){session.close();session=null;}
        if(modern!=null){modern.close();modern=null;}
        if(legacy!=null){try{legacy.lock();}catch(Exception ignored){}try{legacy.stopPreview();}catch(Exception ignored){}try{legacy.release();}catch(Exception ignored){}legacy=null;}
        if(display!=null){display.release();display=null;}
        opened=null;recordSize=null;buttons();
    }
    void usb(){
        UsbManager um=(UsbManager)getSystemService(USB_SERVICE);int cameras=0;
        if(um!=null)for(UsbDevice d:um.getDeviceList().values()){
            boolean uvc=d.getDeviceClass()==UsbConstants.USB_CLASS_VIDEO;
            for(int i=0;i<d.getInterfaceCount();i++)uvc|=d.getInterface(i).getInterfaceClass()==UsbConstants.USB_CLASS_VIDEO;
            if(uvc){cameras++;line(String.format(Locale.US,"USB Video · %04x:%04x",d.getVendorId(),d.getProductId()));}
        }
        line(cameras==0?"ما في جهاز USB Video ظاهر. هيدا الفحص ما بيشوف مداخل الكاميرا الداخلية.":"عدد اجهزة USB Video: "+cameras+". فتحها هون يتطلب ظهورها بقائمة Android.");
    }
    void extras(){
        if(!parked){line("اكد ان السيارة واقفة اولا.");return;}
        new AlertDialog.Builder(this).setTitle("خيارات فحص اضافية").setItems(new String[]{"فحص USB Video","فتح تطبيق الكاميرا الاصلي","فتح تطبيق الفيديو الاصلي","الملفات المحفوظة بهالتطبيق"},(d,n)->{
            if(n==0){usb();return;}
            if(n==3){captures();return;}
            closeCamera(true);
            try{startActivity(new Intent(n==1?MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA:MediaStore.INTENT_ACTION_VIDEO_CAMERA));}
            catch(ActivityNotFoundException|SecurityException e){line("ما في تطبيق كاميرا اصلي متاح بهالطريقة.");}
        }).show();
    }
    void captures(){
        File[] files=new File(getFilesDir(),"captures").listFiles(File::isFile);
        if(files==null||files.length==0){new AlertDialog.Builder(this).setTitle("الملفات المحفوظة").setMessage("ما في ملفات داخلية. على الاجهزة الحديثة راجع المعرض > BaselCameraLab.").setPositiveButton("اغلاق",null).show();return;}
        Arrays.sort(files,(a,b)->Long.compare(b.lastModified(),a.lastModified()));
        String[] names=new String[files.length];for(int i=0;i<files.length;i++)names[i]=files[i].getName();
        new AlertDialog.Builder(this).setTitle("اختار ملف لتصديره").setItems(names,(d,n)->{
            exportFile=files[n];Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType(exportFile.getName().endsWith(".mp4")?"video/mp4":"image/jpeg");i.putExtra(Intent.EXTRA_TITLE,exportFile.getName());
            try{startActivityForResult(i,22);}catch(ActivityNotFoundException e){exportFile=null;line("ما في مدير ملفات متاح لحفظ نسخة.");}
        }).setNegativeButton("الغاء",null).show();
    }
    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(req!=22)return;File source=exportFile;exportFile=null;
        if(res!=RESULT_OK||source==null||data==null||data.getData()==null)return;
        android.net.Uri uri=data.getData();
        new Thread(()->{
            try(InputStream in=new FileInputStream(source);OutputStream out=getContentResolver().openOutputStream(uri)){
                if(out==null)throw new IOException();byte[] buf=new byte[65536];for(int n;(n=in.read(buf))!=-1;)out.write(buf,0,n);
                ui.post(()->{if(!isFinishing())line("انحفظت نسخة بالملف اللي اخترته.");});
            }catch(Exception e){ui.post(()->{if(!isFinishing())line("تعذر تصدير الملف.");});}
        }).start();
    }
    @Override protected void onResume(){super.onResume();active=true;buttons();}
    @Override protected void onPause(){active=false;closeCamera(true);super.onPause();}
}
