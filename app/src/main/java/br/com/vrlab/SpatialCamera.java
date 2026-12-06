package br.com.vrlab;

import android.graphics.Bitmap;
import android.media.Image;
import android.opengl.*;
import android.os.SystemClock;
import com.google.ar.core.*;
import com.google.ar.core.exceptions.NotYetAvailableException;
import java.nio.ByteBuffer;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Owns the ARCore camera and EGL context on a single thread. Never runs CameraX concurrently. */
final class SpatialCamera {
    private final MainActivity activity; private final Tracking tracking; private final ExecutorService hands;
    private final ScheduledExecutorService loop=Executors.newSingleThreadScheduledExecutor();
    private final AtomicBoolean processing=new AtomicBoolean();
    private volatile boolean stopped; private Session session; private EGLDisplay display=EGL14.EGL_NO_DISPLAY;
    private EGLContext context=EGL14.EGL_NO_CONTEXT; private EGLSurface surface=EGL14.EGL_NO_SURFACE;
    private long lastImage,lastTimestamp; private int[] pixels; private int outputW,outputH;
    volatile SpatialMath.Pose pose; volatile String status="Iniciando 6DoF";
    volatile boolean trackingNow; volatile float horizontalFov;
    SpatialCamera(MainActivity a,Tracking t,ExecutorService hands){activity=a;tracking=t;this.hands=hands;}
    void start(int rotation){loop.execute(()->{try{
        if(stopped)return;
        display=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);int[] version=new int[2];
        if(!EGL14.eglInitialize(display,version,0,version,1))throw new IllegalStateException("EGL init");
        int[] attrib={EGL14.EGL_RENDERABLE_TYPE,EGL14.EGL_OPENGL_ES2_BIT,EGL14.EGL_SURFACE_TYPE,EGL14.EGL_PBUFFER_BIT,EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_NONE};
        EGLConfig[] configs=new EGLConfig[1];int[] count=new int[1];if(!EGL14.eglChooseConfig(display,attrib,0,configs,0,1,count,0)||count[0]==0)throw new IllegalStateException("EGL config");
        context=EGL14.eglCreateContext(display,configs[0],EGL14.EGL_NO_CONTEXT,new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION,2,EGL14.EGL_NONE},0);
        surface=EGL14.eglCreatePbufferSurface(display,configs[0],new int[]{EGL14.EGL_WIDTH,1,EGL14.EGL_HEIGHT,1,EGL14.EGL_NONE},0);
        if(!EGL14.eglMakeCurrent(display,surface,surface,context))throw new IllegalStateException("EGL current");
        int[] tex=new int[1];GLES20.glGenTextures(1,tex,0);GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,tex[0]);GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_LINEAR);GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,GLES20.GL_TEXTURE_MAG_FILTER,GLES20.GL_LINEAR);GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,GLES20.GL_TEXTURE_WRAP_S,GLES20.GL_CLAMP_TO_EDGE);GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,GLES20.GL_TEXTURE_WRAP_T,GLES20.GL_CLAMP_TO_EDGE);
        session=new Session(activity);com.google.ar.core.Config cfg=new com.google.ar.core.Config(session);cfg.setUpdateMode(com.google.ar.core.Config.UpdateMode.LATEST_CAMERA_IMAGE);cfg.setPlaneFindingMode(com.google.ar.core.Config.PlaneFindingMode.DISABLED);cfg.setLightEstimationMode(com.google.ar.core.Config.LightEstimationMode.DISABLED);session.configure(cfg);
        outputW=640;outputH=480;session.setDisplayGeometry(rotation,outputW,outputH);session.setCameraTextureName(tex[0]);session.resume();status="6DoF: procurando referências";
        tick();
    }catch(Exception e){fail(e);}});}
    private void tick(){if(stopped)return;try{
        Frame f=session.update();Camera cam=f.getCamera();trackingNow=cam.getTrackingState()==TrackingState.TRACKING;
        if(trackingNow){float[] m=new float[16];cam.getDisplayOrientedPose().toMatrix(m,0);pose=new SpatialMath.Pose(new float[]{m[0],m[4],m[8],m[1],m[5],m[9],m[2],m[6],m[10]},new float[]{m[12],m[13],m[14]});status="6DoF ativo";}else status="6DoF: mova devagar / ilumine";
        float[] projection=new float[16];cam.getProjectionMatrix(projection,0,.1f,100f);if(projection[0]>0)horizontalFov=(float)Math.toDegrees(2*Math.atan(1/projection[0]));
        long now=SystemClock.uptimeMillis();if(f.getTimestamp()!=0&&f.getTimestamp()!=lastTimestamp&&now-lastImage>=66&&processing.compareAndSet(false,true)){
            Bitmap b=null;try(Image im=f.acquireCameraImage()){b=convert(f,im);lastTimestamp=f.getTimestamp();lastImage=now;}catch(NotYetAvailableException ignored){}catch(RuntimeException e){status="Imagem AR: "+e.getClass().getSimpleName();}
            if(b!=null){final Bitmap frame=b;try{hands.execute(()->{try{if(!stopped)tracking.analyzeBitmap(frame,now);}finally{frame.recycle();processing.set(false);}});}catch(RejectedExecutionException e){frame.recycle();processing.set(false);}}else processing.set(false);
        }
        if(!stopped)loop.schedule(this::tick,16,TimeUnit.MILLISECONDS);
    }catch(Exception e){if(!stopped)fail(e);}}
    private Bitmap convert(Frame f,Image im){
        int w=im.getWidth(),h=im.getHeight();float[] corners=new float[6];f.transformCoordinates2d(Coordinates2d.VIEW_NORMALIZED,new float[]{0,0,1,0,0,1},Coordinates2d.IMAGE_NORMALIZED,corners);
        if(pixels==null)pixels=new int[outputW*outputH];Image.Plane[] planes=im.getPlanes();ByteBuffer yb=planes[0].getBuffer(),ub=planes[1].getBuffer(),vb=planes[2].getBuffer();int y0=yb.position(),u0=ub.position(),v0=vb.position();
        for(int y=0;y<outputH;y++){float v=(y+.5f)/outputH;for(int x=0;x<outputW;x++){float u=(x+.5f)/outputW;int sx=(int)((corners[0]+u*(corners[2]-corners[0])+v*(corners[4]-corners[0]))*w),sy=(int)((corners[1]+u*(corners[3]-corners[1])+v*(corners[5]-corners[1]))*h);sx=Math.max(0,Math.min(w-1,sx));sy=Math.max(0,Math.min(h-1,sy));int yy=(yb.get(y0+sy*planes[0].getRowStride()+sx*planes[0].getPixelStride())&255)-16;int uu=(ub.get(u0+(sy/2)*planes[1].getRowStride()+(sx/2)*planes[1].getPixelStride())&255)-128;int vv=(vb.get(v0+(sy/2)*planes[2].getRowStride()+(sx/2)*planes[2].getPixelStride())&255)-128;int c=Math.max(0,yy)*298;pixels[y*outputW+x]=0xff000000|clip((c+409*vv+128)>>8)<<16|clip((c-100*uu-208*vv+128)>>8)<<8|clip((c+516*uu+128)>>8);}}
        Bitmap b=Bitmap.createBitmap(outputW,outputH,Bitmap.Config.ARGB_8888);b.setPixels(pixels,0,outputW,0,0,outputW,outputH);return b;
    }
    private static int clip(int v){return Math.max(0,Math.min(255,v));}
    private void fail(Exception e){status="ARCore: "+e.getClass().getSimpleName();activity.runOnUiThread(()->activity.spatialFailed(this,status));}
    void stop(Runnable done){stopped=true;try{loop.execute(()->{try{if(session!=null){try{session.pause();}catch(Exception ignored){}session.close();session=null;}}finally{if(display!=EGL14.EGL_NO_DISPLAY){EGL14.eglMakeCurrent(display,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT);if(surface!=EGL14.EGL_NO_SURFACE)EGL14.eglDestroySurface(display,surface);if(context!=EGL14.EGL_NO_CONTEXT)EGL14.eglDestroyContext(display,context);EGL14.eglTerminate(display);}loop.shutdown();activity.runOnUiThread(done);}});}catch(RejectedExecutionException ignored){activity.runOnUiThread(done);}}
}
