package br.com.vrlab;

import android.app.Presentation;
import android.content.Context;
import android.graphics.*;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.os.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.webkit.*;
import org.json.JSONObject;
import java.nio.ByteBuffer;
import java.util.ArrayList;

/** One hardware-rendered WebView on an app-private virtual display. Both VR eyes reuse one image. */
final class BrowserPanel {
    static final int W=960, TOP=160, H=380, KEY_TOP=60, KEY_H=256;
    private final MainActivity a;
    private final Object frameLock=new Object();
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private Bitmap frame; private int frameWidth; private ByteBuffer packed;
    private HandlerThread captureThread; private ImageReader reader;
    private VirtualDisplay display; private Presentation presentation; private WebView web;
    private volatile boolean active,closed; private long lastCapture;
    private boolean keyboard,addressMode,shift,symbols,pressed; private long downTime;
    private float lastX,lastY; private boolean moved; private String address="",status="",error="";
    private final ArrayList<Key> keys=new ArrayList<>(); private boolean keysShift,keysSymbols;
    private static final class Key { final RectF r; final String label; Key(float x,float y,float w,float h,String s){r=new RectF(x,y,x+w,y+h);label=s;} }
    BrowserPanel(MainActivity activity){a=activity;}
    void open(){if(closed)return;active=true;if(web==null){try{create();}catch(Exception e){error="Tela virtual indisponível: "+e.getClass().getSimpleName();dispose();}}else{try{display.setSurface(reader.getSurface());web.onResume();}catch(Exception e){error="Falha ao reabrir navegador";dispose();}}}
    void hide(){active=false;cancel();keyboard=false;addressMode=false;if(web!=null){web.onPause();if(display!=null)display.setSurface(null);}}
    void suspend(){active=false;cancel();if(web!=null){web.onPause();if(display!=null)display.setSurface(null);}}
    void resume(){open();}
    void close(){closed=true;active=false;cancel();dispose();}
    private void create(){
        error="";status="Abrindo navegador...";lastCapture=0;
        captureThread=new HandlerThread("VR-web-capture");captureThread.start();
        reader=ImageReader.newInstance(W,H,PixelFormat.RGBA_8888,3);
        reader.setOnImageAvailableListener(this::capture,new Handler(captureThread.getLooper()));
        DisplayManager dm=(DisplayManager)a.getSystemService(Context.DISPLAY_SERVICE);
        display=dm.createVirtualDisplay("VR Lab Web",W,H,160,reader.getSurface(),DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY|DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION);
        if(display==null)throw new IllegalStateException("Sem display");
        presentation=new Presentation(a,display.getDisplay());presentation.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window win=presentation.getWindow();if(win!=null){win.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED|WindowManager.LayoutParams.FLAG_FULLSCREEN);win.setBackgroundDrawableResource(android.R.color.white);}
        web=new WebView(presentation.getContext()){
            // All typing is routed through our virtual keyboard, not the phone IME.
            @Override public InputConnection onCreateInputConnection(EditorInfo attrs){return null;}
        };
        web.setBackgroundColor(Color.WHITE);web.setFocusable(true);web.setFocusableInTouchMode(true);
        WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSafeBrowsingEnabled(true);s.setSupportMultipleWindows(false);s.setJavaScriptCanOpenWindowsAutomatically(false);s.setMediaPlaybackRequiresUserGesture(true);s.setUseWideViewPort(true);s.setLoadWithOverviewMode(true);s.setBuiltInZoomControls(false);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){return !BrowserRules.allowed(req.getUrl().toString());}
            @Override public void onPageStarted(WebView v,String url,Bitmap icon){if(!addressMode)address=url;error="";status="Carregando...";}
            @Override public void onPageFinished(WebView v,String url){if(!addressMode)address=url;status="";}
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame()){error="Não foi possível abrir o site";status="";}}
            @Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail detail){a.runOnUiThread(()->{if(web==v){error="Navegador interrompido. Volte ao início e abra novamente.";dispose();}});return true;}
        });
        web.setWebChromeClient(new WebChromeClient(){@Override public void onPermissionRequest(PermissionRequest request){request.deny();}});
        presentation.setContentView(web);presentation.show();if(win!=null){win.setLayout(W,H);win.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);}
        web.loadUrl(BrowserRules.HOME);
    }
    private void capture(ImageReader source){
        try(Image img=source.acquireLatestImage()){
            if(img==null||!active||closed)return;long now=SystemClock.uptimeMillis();if(now-lastCapture<83)return;lastCapture=now;
            Image.Plane plane=img.getPlanes()[0];if(plane.getPixelStride()!=4)return;ByteBuffer buf=plane.getBuffer();int stride=plane.getRowStride();if(stride<W*4)return;
            // Last row may omit alignment padding. Copy rows into one contiguous reusable buffer.
            synchronized(frameLock){if(!active||closed)return;if(frame==null){frame=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);frameWidth=W;packed=ByteBuffer.allocateDirect(W*H*4);}packed.clear();for(int y=0;y<H;y++){int start=y*stride,end=start+W*4;if(end>buf.capacity())return;buf.limit(buf.capacity());buf.position(start);buf.limit(end);packed.put(buf);}packed.flip();frame.copyPixelsFromBuffer(packed);}
        }catch(IllegalStateException|IllegalArgumentException ignored){}
    }
    private void dispose(){
        active=false;pressed=false;WebView old=web;web=null;
        if(old!=null){try{old.stopLoading();}catch(Exception ignored){}try{android.view.ViewParent parent=old.getParent();if(parent instanceof ViewGroup)((ViewGroup)parent).removeView(old);}catch(Exception ignored){}try{old.destroy();}catch(Exception ignored){}}
        if(presentation!=null){try{presentation.dismiss();}catch(Exception ignored){}presentation=null;}
        if(display!=null){display.release();display=null;}
        if(reader!=null){reader.setOnImageAvailableListener(null,null);reader.close();reader=null;}
        if(captureThread!=null){captureThread.quitSafely();captureThread=null;}
        synchronized(frameLock){if(frame!=null){frame.recycle();frame=null;}packed=null;frameWidth=0;}
    }
    private void rect(Canvas c,float x,float y,float w,float h,int color){p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,7,7,p);}
    private void text(Canvas c,String s,float x,float y,float size,int color){p.setColor(color);p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));p.setTextSize(size);c.drawText(s,x,y,p);}
    private void button(Canvas c,float x,float y,float w,float h,String s){rect(c,x,y,w,h,0xff30475e);p.setTextSize(21);p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));text(c,s,x+(w-p.measureText(s))/2,y+h/2+7,21,Color.WHITE);}
    void draw(Canvas c){
        p.setColor(Color.WHITE);c.drawRect(0,TOP,W,540,p);
        synchronized(frameLock){if(frame!=null)c.drawBitmap(frame,new Rect(0,0,frameWidth,H),new Rect(0,TOP,W,540),p);else text(c,"Carregando a tela virtual...",28,200,24,0xff30475e);}
        p.setColor(0xff192638);c.drawRect(0,98,W,TOP,p);
        button(c,8,103,54,48,"‹");button(c,66,103,54,48,"›");button(c,124,103,62,48,"↻");button(c,190,103,70,48,"Início");
        rect(c,264,103,522,48,addressMode?0xff49657e:0xff101b29);c.save();c.clipRect(274,104,776,150);String shown=address.isEmpty()?"Pesquisar ou digitar endereço":address;p.setTextSize(23);p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));while(shown.length()>1&&p.measureText(shown)>500)shown=addressMode?shown.substring(1):shown.substring(0,shown.length()-1);text(c,shown,274,135,23,Color.WHITE);c.restore();
        button(c,790,103,162,48,keyboard?"Ocultar teclado":"Teclado");
        if(!error.isEmpty()||!status.isEmpty()){p.setColor(0xff23384e);c.drawRect(0,TOP,W,TOP+34,p);text(c,error.isEmpty()?status:error,12,TOP+24,20,Color.WHITE);}
        
    }
    private void layoutKeys(){if(!keys.isEmpty()&&keysShift==shift&&keysSymbols==symbols)return;keys.clear();keysShift=shift;keysSymbols=symbols;String[] rows=symbols?new String[]{"1234567890","@#%&*()-_+","/:;!?.,="}:new String[]{"qwertyuiop","asdfghjkl","zxcvbnm"};for(int row=0;row<3;row++){String str=rows[row];float step=78, x=(W-str.length()*step)/2;for(int i=0;i<str.length();i++){String k=str.substring(i,i+1);keys.add(new Key(x+i*step,KEY_TOP+4+row*44,step-5,40,shift?k.toUpperCase(java.util.Locale.ROOT):k));}}String[] bottom={"ABC/123","Shift","/",".","Espaço","Apagar","Ir/Enter","Fechar"};float[] widths={116,88,58,58,240,112,128,112};float x=8;for(int i=0;i<bottom.length;i++){keys.add(new Key(x,KEY_TOP+136,widths[i]-5,44,bottom[i]));x+=widths[i];}}
    boolean content(float x,float y){return x>=0&&x<W&&y>=TOP&&y<540&&error.isEmpty()&&web!=null;}
    boolean chrome(float x,float y){return y>=98&&y<TOP;}
    boolean keyboardVisible(){return keyboard;}
    void closeKeyboard(){keyboard=false;addressMode=false;}
    void drawKeyboard(Canvas c,float distance,float curve){
        c.drawColor(0xff111e2d);p.setColor(0xff23384e);c.drawRect(0,0,W,56,p);
        text(c,String.format(java.util.Locale.US,"TECLADO  •  %.2f m  •  %.0f°",distance,curve),18,36,24,Color.WHITE);
        text(c,"SEGURE PARA MOVER",410,35,18,0xffb1cde0);
        button(c,650,7,90,42,"− dist.");button(c,746,7,90,42,"+ dist.");button(c,842,7,110,42,"Fechar");
        layoutKeys();for(Key k:keys){rect(c,k.r.left,k.r.top,k.r.width(),k.r.height(),0xff30475e);p.setTextSize(26);p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));text(c,k.label,k.r.centerX()-p.measureText(k.label)/2,k.r.centerY()+9,26,Color.WHITE);}
        p.setColor(0xff64849e);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawRect(2,2,W-2,KEY_H-2,p);p.setStyle(Paint.Style.FILL);
    }
    boolean keyArea(float x,float y){if(!keyboard||y<KEY_TOP)return false;layoutKeys();for(Key k:keys)if(k.r.contains(x,y))return true;return false;}
    boolean externalKeyArea(float x,float y){if(y<KEY_TOP)return false;layoutKeys();for(Key k:keys)if(k.r.contains(x,y))return true;return false;}
    void externalKeyboardClick(float x,float y,java.util.function.Consumer<String> sink){layoutKeys();for(Key k:keys)if(k.r.contains(x,y)){String label=k.label;if(label.equals("ABC/123")){symbols=!symbols;return;}if(label.equals("Shift")){shift=!shift;return;}sink.accept(label);if(shift)shift=false;return;}}
    void keyboardClick(float x,float y){if(!keyboard)return;layoutKeys();for(Key k:keys)if(k.r.contains(x,y)){key(k.label);return;}}
    void click(float x,float y){if(y>=103&&y<151){cancel();if(x<64){if(web!=null&&web.canGoBack())web.goBack();}else if(x<122){if(web!=null&&web.canGoForward())web.goForward();}else if(x<188){if(web!=null)web.reload();}else if(x<262){navigate(BrowserRules.HOME);}else if(x<788){addressMode=true;keyboard=true;address="";}else{keyboard=!keyboard;addressMode=false;}return;}}
    private void navigate(String s){if(web==null)return;try{String url=BrowserRules.navigate(s);address=url;keyboard=false;addressMode=false;error="";web.loadUrl(url);}catch(IllegalArgumentException e){error=e.getMessage();}}
    private void key(String k){switch(k){case "ABC/123":symbols=!symbols;return;case "Shift":shift=!shift;return;case "Fechar":keyboard=false;addressMode=false;return;case "Ir/Enter":if(addressMode)navigate(address);else type("",false,true);return;case "Apagar":if(addressMode){if(!address.isEmpty())address=address.substring(0,address.length()-1);}else type("",true,false);return;case "Espaço":k=" ";break;default:break;}if(addressMode){if(address.length()<2048)address+=k;}else type(k,false,false);if(shift)shift=false;}
    private void type(String text,boolean delete,boolean enter){if(web==null)return;String js="(function(t,d,e){var a=document.activeElement;if(!a)return false;if(e){var ok=a.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',code:'Enter',bubbles:true,cancelable:true}));a.dispatchEvent(new KeyboardEvent('keyup',{key:'Enter',code:'Enter',bubbles:true}));if(ok&&a.form&&a.tagName==='INPUT'&&a.form.requestSubmit)a.form.requestSubmit();return true;}if(a.isContentEditable){document.execCommand(d?'delete':'insertText',false,t);return true;}if(a.tagName!=='INPUT'&&a.tagName!=='TEXTAREA')return false;try{var s=a.selectionStart,n=a.selectionEnd;if(s==null||n==null){s=n=a.value.length;}if(d&&s===n)s=Math.max(0,s-1);var v=a.value.slice(0,s)+(d?'':t)+a.value.slice(n);var proto=a.tagName==='INPUT'?HTMLInputElement.prototype:HTMLTextAreaElement.prototype;Object.getOwnPropertyDescriptor(proto,'value').set.call(a,v);try{a.setSelectionRange(s+(d?0:t.length),s+(d?0:t.length));}catch(_){}a.dispatchEvent(new Event('input',{bubbles:true}));return true;}catch(_){return false;}})("+JSONObject.quote(text)+","+delete+","+enter+")";web.evaluateJavascript(js,result->{if("false".equals(result))status="Selecione um campo de texto";else status="";});}
    void down(float x,float y){if(!content(x,y))return;addressMode=false;web.requestFocus();pressed=true;moved=false;downTime=SystemClock.uptimeMillis();lastX=x;lastY=y;send(MotionEvent.ACTION_DOWN,x,y);}
    void move(float x,float y){if(!pressed)return;if(!content(x,y)){cancel();return;}if(Math.abs(x-lastX)+Math.abs(y-lastY)<(moved?3:12))return;moved=true;lastX=x;lastY=y;send(MotionEvent.ACTION_MOVE,x,y);}
    void up(){if(pressed){send(MotionEvent.ACTION_UP,lastX,lastY);pressed=false;}}
    void cancel(){if(pressed){send(MotionEvent.ACTION_CANCEL,lastX,lastY);pressed=false;}}
    private void send(int action,float x,float y){if(web==null)return;int[] loc=new int[2];web.getLocationOnScreen(loc);MotionEvent ev=MotionEvent.obtain(downTime,SystemClock.uptimeMillis(),action,x-loc[0],y-TOP-loc[1],0);ev.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);try{web.dispatchTouchEvent(ev);}finally{ev.recycle();}}
}
