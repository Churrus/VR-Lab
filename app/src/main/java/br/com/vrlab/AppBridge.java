package br.com.vrlab;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.os.Binder;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/** Shizuku user service. Only fixed, display-scoped operations; no arbitrary shell command. */
public final class AppBridge extends IAppBridge.Stub {
    private final Context context;
    private final int owner;
    private int activeDisplay=-1;
    private final GameTouch game=new GameTouch();
    public AppBridge(Context c){context=c;owner=c.getApplicationInfo().uid;}
    private void caller(){if(Binder.getCallingUid()!=owner)throw new SecurityException("Invalid caller");}
    private boolean display(int id){
        if(id<=0)return false;
        try{DisplayManager dm=(DisplayManager)context.getSystemService(Context.DISPLAY_SERVICE);Display d=dm.getDisplay(id);return d!=null&&d.isValid()&&"VR Lab Android".equals(d.getName());}catch(Exception e){return false;}
    }
    private static String run(String... command){
        Process p=null;try{p=new ProcessBuilder(command).redirectErrorStream(true).start();if(!p.waitFor(8,TimeUnit.SECONDS)){p.destroyForcibly();return "Tempo limite";}ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=p.getInputStream()){byte[] b=new byte[1024];int n;while((n=in.read(b))!=-1&&out.size()<8192)out.write(b,0,n);}String s=out.toString("UTF-8");return p.exitValue()==0&&!s.contains("Error:")&&!s.contains("Exception")&&!s.contains("Activity not started")?"OK":s.isEmpty()?"Falha no Android":s.substring(0,Math.min(s.length(),220));}catch(Exception e){return e.getClass().getSimpleName();}finally{if(p!=null)p.destroy();}
    }
    @Override public synchronized String launch(int id,String component){caller();if(!display(id)||component==null||!component.matches("[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+")||component.startsWith("br.com.vrlab/"))return "Tela ou aplicativo inválido";game.cancel();String s=run("/system/bin/am","start","--display",String.valueOf(id),"-f","0x18000000","-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER","-n",component);if("OK".equals(s))activeDisplay=id;return s;}
    private boolean input(int id){return id==activeDisplay&&display(id);}
    private boolean point(int x,int y){return x>=0&&x<960&&y>=0&&y<380;}
    @Override public synchronized String gesture(int id,int x,int y,int x2,int y2,int ms){caller();if(!input(id)||!point(x,y)||!point(x2,y2))return "Tela inválida";String d=String.valueOf(id);if(Math.abs(x-x2)+Math.abs(y-y2)<12)return run("/system/bin/input","-d",d,"tap",""+x,""+y);return run("/system/bin/input","-d",d,"swipe",""+x,""+y,""+x2,""+y2,""+Math.max(80,Math.min(ms,800)));}
    @Override public synchronized String key(int id,int code){caller();if(!input(id)||(code!=66&&code!=67))return "Tecla inválida";return run("/system/bin/input","-d",""+id,"keyevent",""+code);}
    @Override public synchronized String text(int id,String value){caller();if(!input(id)||value==null||!value.matches("[a-zA-Z0-9 .,_@!?/:+=-]{1,32}"))return "Caractere não suportado";return run("/system/bin/input","-d",""+id,"text",value.replace(" ","%s"));}
    @Override public synchronized String gameFrame(int id,float[] state){caller();if(!input(id))return "Tela inválida";return game.update(id,state);}
    @Override public synchronized void gameCancel(int id){caller();if(id==activeDisplay)game.cancel();}
    @Override public synchronized void destroy(){game.cancel();System.exit(0);}
}
