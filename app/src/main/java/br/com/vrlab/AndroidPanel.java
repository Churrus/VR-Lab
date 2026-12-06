package br.com.vrlab;

import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.hardware.display.*;
import android.media.*;
import android.os.*;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.*;
import rikka.shizuku.Shizuku;

/** One experimental external-app display. No screen mirroring, secure surfaces or force stops. */
final class AndroidPanel {
    static final int W=960,H=380,TOP=160;
    // AOSP hidden flag: finish tasks on display removal instead of moving them to the phone.
    private static final int DESTROY_CONTENT_ON_REMOVAL=1 << 8;
    private MainActivity a;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final ArrayList<Entry> entries=new ArrayList<>();
    private final Object frameLock=new Object();
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Shizuku.UserServiceArgs args;
    private IAppBridge bridge; private boolean binding,opened,closed,busy,keyboard,pressed,shift; private int page; private volatile int generation;
    private volatile boolean captureActive,gameCapture; private boolean gameBusy; private volatile int gameEpoch; private String gameStatus=""; private volatile int displayId=-1; private long lastFrame;
    private VirtualDisplay display;private volatile ImageReader reader;private HandlerThread thread;
    private Bitmap frame;private ByteBuffer buffer;
    private String status="",title="",component="";private int downX,downY,lastX,lastY;private long downTime; private boolean dragged; private int sentCount;
    private final Shizuku.OnRequestPermissionResultListener permission=(code,result)->{if(code==74)a.runOnUiThread(()->{if(opened&&!closed){status=result==PackageManager.PERMISSION_GRANTED?"Autorizado. Selecione um aplicativo.":"Permissão negada";}});};
    private final Shizuku.OnBinderDeadListener dead=()->a.runOnUiThread(()->{if(!closed){release();bridge=null;binding=false;status="Shizuku desconectado";}});
    private final ServiceConnection connection=new ServiceConnection(){public void onServiceConnected(ComponentName name,IBinder binder){if(closed)return;binding=false;bridge=IAppBridge.Stub.asInterface(binder);if(opened&&!component.isEmpty()&&display==null)startDisplay();}public void onServiceDisconnected(ComponentName name){bridge=null;binding=false;release();status="Serviço desconectado";}};
    private static final class Entry {String label,component;Drawable icon;}
    AndroidPanel(MainActivity activity){a=activity;args=new Shizuku.UserServiceArgs(new ComponentName(a,AppBridge.class)).daemon(false).processNameSuffix("android_apps").version(9);Shizuku.addRequestPermissionResultListener(permission);Shizuku.addBinderDeadListener(dead);}
    void open(){opened=true;status="Selecione um aplicativo";if(entries.isEmpty())load();}
    private void load(){entries.clear();Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);PackageManager pm=a.getPackageManager();for(ResolveInfo r:pm.queryIntentActivities(i,0)){if(r.activityInfo==null||r.activityInfo.packageName.equals(a.getPackageName()))continue;Entry e=new Entry();e.label=r.loadLabel(pm).toString();e.component=new ComponentName(r.activityInfo.packageName,r.activityInfo.name).flattenToString();e.icon=r.loadIcon(pm);entries.add(e);}entries.sort(Comparator.comparing(e->e.label.toLowerCase(Locale.ROOT)));page=0;}
    private boolean authorized(){try{return Shizuku.pingBinder()&&Shizuku.getVersion()>=13&&Shizuku.getUid()==2000&&Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED;}catch(Exception e){return false;}}
    private void connect(){try{if(!Shizuku.pingBinder()){status="Inicie o Shizuku pela depuração sem fio";return;}if(Shizuku.getVersion()<13||Shizuku.getUid()!=2000){status="Use Shizuku 13+ em modo ADB, sem root";return;}if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){if(Shizuku.shouldShowRequestPermissionRationale()){status="Autorize o VR Lab dentro do Shizuku";return;}Shizuku.requestPermission(74);status="Autorize e selecione novamente";return;}if(bridge!=null){startDisplay();return;}if(!binding){binding=true;status="Conectando ao Shizuku...";Shizuku.bindUserService(args,connection);}}catch(Exception e){binding=false;status="Shizuku: "+e.getClass().getSimpleName();}}
    private void select(Entry e){release();component=e.component;title=e.label;connect();}
    private void startDisplay(){if(!opened||closed||!authorized()||bridge==null||component.isEmpty())return;try{captureActive=true;lastFrame=0;thread=new HandlerThread("VR-app-capture");thread.start();reader=ImageReader.newInstance(W,H,PixelFormat.RGBA_8888,3);reader.setOnImageAvailableListener(this::capture,new Handler(thread.getLooper()));DisplayManager dm=(DisplayManager)a.getSystemService(Context.DISPLAY_SERVICE);display=dm.createVirtualDisplay("VR Lab Android",W,H,160,reader.getSurface(),DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC|DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY|DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION|DESTROY_CONTENT_ON_REMOVAL);if(display==null)throw new IllegalStateException("Display nulo");displayId=display.getDisplay().getDisplayId();int id=displayId,g=generation;String c=component;IAppBridge b=bridge;status="Abrindo "+title+"...";busy=true;worker.execute(()->{if(g!=generation)return;String s;try{s=b.launch(id,c);}catch(Exception ex){s=ex.getClass().getSimpleName();}String result=s;a.runOnUiThread(()->{if(g!=generation||closed)return;busy=false;if(!"OK".equals(result)){release();status="Não abriu: "+result;}else status="Tela vazia? App pode ser incompatível";});});}catch(Exception e){release();status="Tela virtual não suportada: "+e.getClass().getSimpleName();}}
    private void capture(ImageReader src){try(Image im=src.acquireLatestImage()){if(im==null||!captureActive||src!=reader)return;long now=SystemClock.uptimeMillis();if(now-lastFrame<(gameCapture?33:83))return;lastFrame=now;Image.Plane pl=im.getPlanes()[0];if(pl.getPixelStride()!=4)return;ByteBuffer buf=pl.getBuffer();int stride=pl.getRowStride();if(stride<W*4)return;synchronized(frameLock){if(!captureActive||src!=reader)return;if(frame==null){frame=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);buffer=ByteBuffer.allocateDirect(W*H*4);}buffer.clear();int limit=buf.limit();for(int y=0;y<H;y++){int s=y*stride;if(s+W*4>limit)return;buf.limit(limit);buf.position(s);buf.limit(s+W*4);buffer.put(buf);}buffer.flip();frame.copyPixelsFromBuffer(buffer);}}catch(IllegalStateException|IllegalArgumentException ignored){}}
    void release(){stopGame();generation++;captureActive=false;pressed=false;dragged=false;sentCount=0;keyboard=false;busy=false;displayId=-1;if(display!=null){display.release();display=null;}if(reader!=null){reader.setOnImageAvailableListener(null,null);reader.close();reader=null;}if(thread!=null){thread.quitSafely();thread=null;}synchronized(frameLock){if(frame!=null){frame.recycle();frame=null;}buffer=null;}component="";}
    void returnToLauncher(){release();status="Selecione um aplicativo";}
    void hide(){opened=false;release();}
    void close(){hide();closed=true;Shizuku.removeRequestPermissionResultListener(permission);Shizuku.removeBinderDeadListener(dead);if(binding||bridge!=null)try{Shizuku.unbindUserService(args,connection,true);}catch(Exception ignored){}worker.shutdownNow();}
    boolean active(){return display!=null;}
    String gamePackage(){int i=component.indexOf('/');return i>0?component.substring(0,i):"";}
    String gameStatus(){return gameStatus;}
    boolean startGame(){if(!active()||busy||bridge==null||!authorized())return false;cancel();keyboard=false;gameCapture=true;gameBusy=false;gameEpoch++;gameStatus="Aguardando comandos";return true;}
    void stopGame(){if(!gameCapture)return;gameCapture=false;gameBusy=false;gameEpoch++;int id=displayId;IAppBridge b=bridge;if(b!=null&&id>0&&!worker.isShutdown())worker.execute(()->{try{b.gameCancel(id);}catch(Exception ignored){}});}
    // Cancel continuous pointers before switching to shell taps. A serial executor orders the operations.
    void pauseGameInput(){if(!gameCapture)return;gameEpoch++;gameBusy=false;gameStatus="Aguardando comandos";int id=displayId,g=generation;IAppBridge b=bridge;
        if(b!=null&&id>0&&!worker.isShutdown())worker.execute(()->{if(g!=generation)return;try{b.gameCancel(id);}catch(Exception ignored){}});}
    boolean gameInputBusy(){return gameBusy;}
    boolean gameTap(float x,float y){if(!gameCapture||gameBusy||!active()||bridge==null||!authorized())return false;
        int px=Math.max(0,Math.min(W-1,(int)x)),py=Math.max(0,Math.min(H-1,(int)y));int id=displayId,g=generation,e=gameEpoch;IAppBridge b=bridge;gameBusy=true;
        worker.execute(()->{if(g!=generation||e!=gameEpoch)return;String result;try{b.gameCancel(id);result=b.gesture(id,px,py,px,py,0);}catch(Exception ex){result=ex.getClass().getSimpleName();}String r=result;a.runOnUiThread(()->{if(g==generation&&e==gameEpoch&&gameCapture){gameBusy=false;gameStatus=r;}});});return true;}
    boolean gameFrame(float[] state){if(!gameCapture||gameBusy||!active()||bridge==null)return false;gameBusy=true;int id=displayId,g=generation,e=gameEpoch;IAppBridge b=bridge;float[] copy=state.clone();worker.execute(()->{if(g!=generation||e!=gameEpoch)return;String result;try{result=b.gameFrame(id,copy);}catch(Exception ex){result=ex.getClass().getSimpleName();}String r=result;a.runOnUiThread(()->{if(g==generation&&e==gameEpoch&&gameCapture){gameBusy=false;gameStatus=r;}});});return true;}
    boolean drawGame(Canvas c,RectF dest){synchronized(frameLock){if(frame==null)return false;p.setColor(Color.WHITE);p.setAlpha(255);c.drawBitmap(frame,null,dest,p);return true;}}
    boolean keyboardVisible(){return keyboard&&active();}
    private void rect(Canvas c,float x,float y,float w,float h,int color){p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,8,8,p);}
    private void txt(Canvas c,String s,float x,float y,int size,int color){p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.DEFAULT);c.drawText(s,x,y,p);}
    private void button(Canvas c,float x,float y,float w,String s){rect(c,x,y,w,48,0xff30475e);txt(c,s,x+12,y+31,22,Color.WHITE);}
    void draw(Canvas c){rect(c,0,98,W,442,0xff192638);if(active()){button(c,8,103,112,"Voltar");button(c,126,103,138,"Apps");button(c,270,103,165,"Teclado");c.save();c.clipRect(445,100,958,155);txt(c,title+" • "+(busy?"Processando...":status),448,135,20,Color.WHITE);c.restore();synchronized(frameLock){if(frame!=null){p.setColor(Color.WHITE);c.drawBitmap(frame,0,TOP,p);}else txt(c,status,20,210,22,Color.WHITE);}return;}button(c,8,103,142,"Anterior");button(c,156,103,142,"Próxima");button(c,304,103,154,"Atualizar");c.save();c.clipRect(468,100,960,155);txt(c,status,470,134,20,Color.WHITE);c.restore();for(int n=0;n<8;n++){int idx=page*8+n;if(idx>=entries.size())break;Entry e=entries.get(idx);int x=15+(n%4)*235,y=174+(n/4)*175;rect(c,x,y,220,158,0xff30475e);e.icon.setBounds(x+78,y+14,x+142,y+78);e.icon.draw(c);c.save();c.clipRect(x+8,y+84,x+212,y+153);txt(c,e.label,x+12,y+116,23,Color.WHITE);c.restore();}txt(c,"Página "+(page+1)+" / "+Math.max(1,(entries.size()+7)/8)+"  •  Shizuku necessário",16,530,20,0xffb1c6d8);}
    boolean content(float x,float y){return active()&&x>=0&&x<W&&y>=TOP&&y<540;}
    void click(float x,float y){if(y>=103&&y<151){if(active()){if(x<264)returnToLauncher();else if(x<435)keyboard=!keyboard;}else if(x<150)page=Math.max(0,page-1);else if(x<298)page=Math.min(Math.max(0,(entries.size()-1)/8),page+1);else if(x<458){load();status="Lista atualizada";}return;}if(!active()&&y>=174&&y<524&&x>=15){int col=(int)(x-15)/235,row=(int)(y-174)/175;int idx=page*8+row*4+col;if(col<4&&row<2&&idx<entries.size()&&(x-15)%235<220&&(y-174)%175<158)select(entries.get(idx));}}
    boolean down(float x,float y){if(!content(x,y)||busy||bridge==null)return false;pressed=true;dragged=false;downX=lastX=(int)x;downY=lastY=(int)y-TOP;downTime=SystemClock.uptimeMillis();return true;}
    void move(float x,float y){if(pressed&&content(x,y)){lastX=(int)x;lastY=(int)y-TOP;dragged|=AppInputRules.isDrag(downX,downY,lastX,lastY);}}
    void cancel(){pressed=false;dragged=false;}
    void up(){if(!pressed)return;pressed=false;int x=downX,y=downY,ms=(int)(SystemClock.uptimeMillis()-downTime);
        boolean moved=AppInputRules.isDrag(x,y,lastX,lastY);
        // A swipe that returns to its starting point is not a new tap.
        if(dragged&&!moved){dragged=false;return;}dragged=false;
        int x2=moved?lastX:x,y2=moved?lastY:y;
        send((b,id)->b.gesture(id,x,y,x2,y2,ms));}
    private interface Call {String run(IAppBridge b,int id)throws Exception;}
    private void send(Call call){if(!active()||busy||bridge==null||!authorized())return;int id=displayId,g=generation;IAppBridge b=bridge;busy=true;long start=SystemClock.uptimeMillis();worker.execute(()->{if(g!=generation)return;String s;try{s=call.run(b,id);}catch(Exception e){s=e.getClass().getSimpleName();}String result=s;long elapsed=SystemClock.uptimeMillis()-start;a.runOnUiThread(()->{if(g==generation&&!closed){busy=false;if("OK".equals(result))status="Comando #"+(++sentCount)+" OK • "+elapsed+" ms";else status="Falha: "+result;}});});}
    private void command(int code,String text){if(busy){status="Aguarde o comando anterior";return;}send((b,id)->text==null?b.key(id,code):b.text(id,text));}
    void closeKeyboard(){keyboard=false;}
    void key(String k){switch(k){case "Fechar":keyboard=false;return;case "Shift":shift=!shift;return;case "Apagar":command(67,null);return;case "Ir/Enter":command(66,null);return;case "Espaço":k=" ";break;}if(shift){k=k.toUpperCase(Locale.ROOT);shift=false;}command(0,k);}
}
