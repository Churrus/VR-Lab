package br.com.vrlab;

import android.os.SystemClock;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.MotionEvent;
import java.lang.reflect.Method;
import java.util.ArrayList;

/** Runs only in the authorized Shizuku shell service. Three independent touch pointers. */
final class GameTouch {
    private static final int LOOK=0,MOVE=1,ACTION=2;
    private static final class Finger {int id;float x,y;Finger(int i,float x,float y){id=i;this.x=x;this.y=y;}}
    private final ArrayList<Finger> fingers=new ArrayList<>();
    private Object manager;private Method inject,setDisplay;private long downTime,lastLook,lastUpdate;private float pendingX,pendingY;private int display=-1;
    GameTouch(){java.util.concurrent.ScheduledExecutorService timer=java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"VR-input-watchdog");t.setDaemon(true);return t;});timer.scheduleAtFixedRate(()->{synchronized(this){if(!fingers.isEmpty()&&SystemClock.uptimeMillis()-lastUpdate>750)cancel();}},250,250,java.util.concurrent.TimeUnit.MILLISECONDS);}
    private void init() throws Exception {
        if(inject!=null)return;
        Class<?> cls;try{cls=Class.forName("android.hardware.input.InputManagerGlobal");}catch(ClassNotFoundException e){cls=Class.forName("android.hardware.input.InputManager");}
        Object m=cls.getMethod("getInstance").invoke(null);
        Method i=cls.getMethod("injectInputEvent",InputEvent.class,int.class);
        Method d;try{d=MotionEvent.class.getMethod("setDisplayId",int.class);}catch(NoSuchMethodException e){d=InputEvent.class.getMethod("setDisplayId",int.class);}
        manager=m;setDisplay=d;inject=i;
    }
    private void emit(int action) throws Exception {
        if(fingers.isEmpty())return;init();int n=fingers.size();MotionEvent.PointerProperties[] pp=new MotionEvent.PointerProperties[n];MotionEvent.PointerCoords[] pc=new MotionEvent.PointerCoords[n];
        for(int i=0;i<n;i++){Finger f=fingers.get(i);pp[i]=new MotionEvent.PointerProperties();pp[i].id=f.id;pp[i].toolType=MotionEvent.TOOL_TYPE_FINGER;pc[i]=new MotionEvent.PointerCoords();pc[i].x=f.x;pc[i].y=f.y;pc[i].pressure=action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL?0:1;pc[i].size=.1f;}
        MotionEvent e=MotionEvent.obtain(downTime,SystemClock.uptimeMillis(),action,n,pp,pc,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
        try{setDisplay.invoke(e,display);if(!Boolean.TRUE.equals(inject.invoke(manager,e,1)))throw new IllegalStateException("Injeção recusada");}finally{e.recycle();}
    }
    private Finger find(int id){for(Finger f:fingers)if(f.id==id)return f;return null;}
    private void add(int id,float x,float y)throws Exception{if(fingers.isEmpty())downTime=SystemClock.uptimeMillis();fingers.add(new Finger(id,x,y));emit(fingers.size()==1?MotionEvent.ACTION_DOWN:MotionEvent.ACTION_POINTER_DOWN|((fingers.size()-1)<<MotionEvent.ACTION_POINTER_INDEX_SHIFT));}
    private void remove(int id)throws Exception{for(int i=0;i<fingers.size();i++)if(fingers.get(i).id==id){emit(fingers.size()==1?MotionEvent.ACTION_UP:MotionEvent.ACTION_POINTER_UP|(i<<MotionEvent.ACTION_POINTER_INDEX_SHIFT));fingers.remove(i);return;}}
    synchronized void cancel(){try{if(!fingers.isEmpty())emit(MotionEvent.ACTION_CANCEL);}catch(Exception ignored){}finally{fingers.clear();pendingX=pendingY=0;lastLook=0;display=-1;}}
    synchronized String update(int id,float[] s){if(!GameRules.valid(s))return "Perfil inválido";try{
        if(display!=id){cancel();display=id;}long now=SystemClock.uptimeMillis();lastUpdate=now;boolean changed=false;
        if(s[GameRules.LOOK]==0){remove(LOOK);pendingX=pendingY=0;}else{
            float dx=s[GameRules.DX],dy=s[GameRules.DY];pendingX+=dx;pendingY+=dy;if(Math.abs(dx)+Math.abs(dy)>.02f)lastLook=now;
            Finger f=find(LOOK);if(f!=null&&now-lastLook>180){remove(LOOK);f=null;pendingX=pendingY=0;}
            if(f==null&&Math.hypot(pendingX,pendingY)>=8){add(LOOK,s[GameRules.LX]*GameRules.W,s[GameRules.LY]*GameRules.H);f=find(LOOK);}
            if(f!=null&&(Math.abs(pendingX)+Math.abs(pendingY)>.05f)){
                float x=f.x+pendingX,y=f.y+pendingY;
                if(x<20||x>940||y<18||y>362){remove(LOOK);add(LOOK,s[GameRules.LX]*GameRules.W,s[GameRules.LY]*GameRules.H);f=find(LOOK);x=f.x+pendingX;y=f.y+pendingY;}
                f.x=GameRules.clamp(x,20,940);f.y=GameRules.clamp(y,18,362);pendingX=pendingY=0;changed=true;
            }else if(f==null&&now-lastLook>180)pendingX=pendingY=0;
        }
        if(s[GameRules.MOVE]==0)remove(MOVE);else{float x=s[GameRules.JX]*GameRules.W,y=s[GameRules.JY]*GameRules.H;Finger f=find(MOVE);if(f==null){add(MOVE,x,y);f=find(MOVE);}float nx=GameRules.clamp(x+s[GameRules.MX]*46,0,959),ny=GameRules.clamp(y+s[GameRules.MY]*46,0,379);if(f.x!=nx||f.y!=ny){f.x=nx;f.y=ny;changed=true;}}
        if(s[GameRules.ACTION]==0)remove(ACTION);else if(find(ACTION)==null)add(ACTION,s[GameRules.AX],s[GameRules.AY]);
        if(changed)emit(MotionEvent.ACTION_MOVE);return "OK";
    }catch(Exception e){cancel();return "Input VR: "+e.getClass().getSimpleName();}}
}
