package br.com.vrlab;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.os.SystemClock;
import android.util.Log;
import androidx.camera.core.ImageProxy;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.core.Delegate;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import java.nio.ByteBuffer;
import java.util.List;

// All MediaPipe operations must run on the same single-thread executor.
final class Tracking {
    static final class Hand {
        final float[][] points, velocity; final boolean pinch; final int id;
        Hand(float[][] p,float[][] v,boolean b,int id){points=p;velocity=v;pinch=b;this.id=id;}
    }
    static final class Frame {
        final Hand[] hands; final long time; final float processingMs, hz, aspect;
        Frame(Hand[] h,long t,float ms,float hz,float aspect){hands=h;time=t;processingMs=ms;this.hz=hz;this.aspect=aspect;}
    }
    final Context context; final Config config;
    volatile Frame latest = new Frame(new Hand[0],0,0,0,1.333f);
    volatile String status="Aguardando câmera";
    private HandLandmarker model; private boolean selectedGpu; private int selectedCount; private long lastTs; private long lastInitFailure;
    private final Hand[] past=new Hand[2]; private final long[] seen=new long[2];
    private final Object previewLock=new Object(); private Bitmap preview; private long previewTime;
    private Bitmap input; private ByteBuffer packed;
    Tracking(Context c,Config cfg){context=c.getApplicationContext();config=cfg;}
    private HandLandmarker create(boolean gpu){
        BaseOptions base=BaseOptions.builder().setModelAssetPath("hand_landmarker.task").setDelegate(gpu?Delegate.GPU:Delegate.CPU).build();
        return HandLandmarker.createFromOptions(context,HandLandmarker.HandLandmarkerOptions.builder().setBaseOptions(base).setRunningMode(RunningMode.VIDEO).setNumHands(config.hands).setMinHandDetectionConfidence(.5f).setMinHandPresenceConfidence(.5f).setMinTrackingConfidence(.5f).build());
    }
    private boolean init(){
        if(model!=null && selectedGpu==config.gpu && selectedCount==config.hands)return true;
        if(selectedGpu==config.gpu && selectedCount==config.hands && SystemClock.uptimeMillis()-lastInitFailure<2000 && lastInitFailure>0)return false;
        closeModel(); selectedGpu=config.gpu;selectedCount=config.hands;
        try {model=create(selectedGpu);status=selectedGpu?"GPU":"CPU";return true;}
        catch(RuntimeException e){Log.w("VRLab","Motor indisponível",e);}
        if(selectedGpu){try{model=create(false);status="CPU (GPU indisponível)";return true;}catch(RuntimeException e){Log.e("VRLab","CPU indisponível",e);}}
        lastInitFailure=SystemClock.uptimeMillis();status="Falha ao iniciar modelo";return false;
    }
    void analyze(ImageProxy image){
        final long start=SystemClock.uptimeMillis(); Bitmap rotated=null; MPImage mp=null;
        try {
            int w=image.getWidth(),h=image.getHeight();
            if(input==null || input.isRecycled() || input.getWidth()!=w || input.getHeight()!=h){if(input!=null&&!input.isRecycled())input.recycle();input=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);}
            ImageProxy.PlaneProxy plane=image.getPlanes()[0]; ByteBuffer src=plane.getBuffer().duplicate();
            int stride=plane.getRowStride(), pixel=plane.getPixelStride(), offset=src.position();
            if(pixel!=4)throw new IllegalStateException("Formato RGBA inesperado");
            if(stride==w*4){input.copyPixelsFromBuffer(src);} else {
                if(packed==null || packed.capacity()!=w*h*4)packed=ByteBuffer.allocateDirect(w*h*4);
                packed.clear();for(int y=0;y<h;y++){ByteBuffer row=src.duplicate();row.position(offset+y*stride);row.limit(offset+y*stride+w*4);packed.put(row);}packed.flip();input.copyPixelsFromBuffer(packed);
            }
            int rotation=image.getImageInfo().getRotationDegrees();
            if(rotation==0)rotated=input;else{Matrix m=new Matrix();m.postRotate(rotation);rotated=Bitmap.createBitmap(input,0,0,w,h,m,false);}
            analyzeBitmap(rotated,start);
        } catch(RuntimeException e){Log.e("VRLab","Camera frame",e);}
        finally {if(rotated!=null&&rotated!=input&&!rotated.isRecycled())rotated.recycle();image.close();}
    }
    void analyzeBitmap(Bitmap rotated,long start){
        MPImage mp=null;
        try {
            if(config.environment==3)publishPreview(rotated);
            if(!init())return;
            mp=new BitmapImageBuilder(rotated).build();
            long ts=Math.max(lastTs+1,SystemClock.uptimeMillis());lastTs=ts;
            HandLandmarkerResult r=model.detectForVideo(mp,ts);
            long now=SystemClock.uptimeMillis(); float aspect=rotated.getWidth()/(float)rotated.getHeight();
            float hz=latest.time>0?1000f/Math.max(1,now-latest.time):0;
            hz=latest.hz==0?hz:.8f*latest.hz+.2f*hz;
            List<List<NormalizedLandmark>> all=r.landmarks(); Hand[] result=new Hand[Math.min(2,all.size())]; boolean[] used=new boolean[2];
            for(int j=0;j<result.length;j++){
                List<NormalizedLandmark> hand=all.get(j);float[][] p=new float[21][3];
                for(int i=0;i<21;i++){NormalizedLandmark l=hand.get(i);p[i]=new float[]{l.x(),l.y(),l.z()};}
                int slot=-1;float best=.22f;
                for(int i=0;i<2;i++){if(used[i]||past[i]==null||now-seen[i]>250)continue;float d=Math3.dist(p[0],past[i].points[0]);if(d<best){best=d;slot=i;}}
                if(slot<0){for(int i=0;i<2;i++)if(!used[i]&&(slot<0||seen[i]<seen[slot]))slot=i;}
                used[slot]=true;Hand old=past[slot];boolean valid=old!=null&&now-seen[slot]<250&&Math3.dist(p[0],old.points[0])<.22f;
                float dt=Math.max(1,now-seen[slot]);float[][] v=new float[21][3];
                // Adaptive low-pass: fast movements get a higher alpha (less lag).
                float movement=valid?Math3.dist(p[0],old.points[0])/dt:0;
                float alpha=Math3.clamp(1-config.smoothing/100f+movement*160,.12f,1);
                float palm=Math.max(.025f,Math3.dist(p[0],p[9]));float pinchRatio=Math3.dist(p[4],p[8])/palm;
                boolean pinch=pinchRatio<(valid&&old.pinch?.42f:.28f);
                if(valid){for(int i=0;i<21;i++)for(int a=0;a<3;a++){float raw=p[i][a];p[i][a]=old.points[i][a]+alpha*(raw-old.points[i][a]);v[i][a]=Math3.clamp((p[i][a]-old.points[i][a])/dt,-.003f,.003f);}}
                result[j]=new Hand(p,v,pinch,slot);past[slot]=result[j];seen[slot]=now;
            }
            latest=new Frame(result,now,now-start,hz,aspect);
        } catch(RuntimeException e){Log.e("VRLab","Frame",e);status="Erro de rastreamento: "+e.getClass().getSimpleName();if(selectedGpu&&model!=null&&status.startsWith("Erro")){closeModel();config.gpu=false;}}
        finally {if(mp!=null)mp.close();}
    }
    private void publishPreview(Bitmap b){synchronized(previewLock){if(preview==null||preview.getWidth()!=b.getWidth()||preview.getHeight()!=b.getHeight()){if(preview!=null)preview.recycle();preview=Bitmap.createBitmap(b.getWidth(),b.getHeight(),Bitmap.Config.ARGB_8888);}new Canvas(preview).drawBitmap(b,0,0,null);previewTime=SystemClock.uptimeMillis();}}
    boolean drawPreview(Canvas c,float halfW,float halfH,float focal,float fov,Paint p){synchronized(previewLock){if(preview==null||SystemClock.uptimeMillis()-previewTime>450)return false;
        float w=2*focal*(float)Math.tan(Math.toRadians(fov/2))*config.cameraZoom,h=w*preview.getHeight()/preview.getWidth();float b=config.cameraBrightness;
        p.setColor(android.graphics.Color.WHITE);p.setAlpha(255);p.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(new float[]{b,0,0,0,0,0,b,0,0,0,0,0,b,0,0,0,0,0,1,0})));
        c.drawBitmap(preview,null,new RectF(halfW-w/2,halfH-h/2,halfW+w/2,halfH+h/2),p);p.setColorFilter(null);return true;}}
    private void closeModel(){if(model!=null){model.close();model=null;}for(int i=0;i<2;i++){past[i]=null;seen[i]=0;}lastTs=0;latest=new Frame(new Hand[0],0,0,0,1.333f);}
    void close(){synchronized(previewLock){if(preview!=null){preview.recycle();preview=null;}}closeModel();if(input!=null){input.recycle();input=null;}}
}
