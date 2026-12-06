package br.com.vrlab;

import android.graphics.*;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.util.Locale;

final class VRView extends View {
    private final MainActivity activity; private final Config config; private final Tracking tracking;
    private final BrowserPanel browser; private final AndroidPanel apps; private final GamingMode gaming; private boolean appsOpen; private int webHand=-1;
    private boolean browserOpen; private int focusedWindow=1, gestureWindow=-1; private int dragWindow=-1, resizeWindow=-1;
    private boolean settingsOpen, maximized;
    private float cameraAspect=4f/3f; private float[] fullGeom;
    private final Bitmap dock=Bitmap.createBitmap(960,DockLayout.H,Bitmap.Config.ARGB_8888), fullApp=Bitmap.createBitmap(960,AndroidPanel.H,Bitmap.Config.ARGB_8888);
    private final Canvas dockCanvas=new Canvas(dock), fullCanvas=new Canvas(fullApp);
    private final Rect fullSource=new Rect(0,AndroidPanel.TOP,960,540),fullDest=new Rect(0,0,960,AndroidPanel.H);
    private static final int MENU=0, WEB=1, KEYBOARD=2, DOCK=3, APP=4;
    private static final int NONE=-1, DRAG=-2, WEB_CONTENT=-3, WEB_CHROME=9, CLOSE_WEB=10, NEAR_WEB=11, FAR_WEB=12, KEY=13, CLOSE_KEY=14, NEAR_KEY=15, FAR_KEY=16;
    private final Bitmap webPanel=Bitmap.createBitmap(960,540,Bitmap.Config.ARGB_8888), appPanel=Bitmap.createBitmap(960,540,Bitmap.Config.ARGB_8888);
    private final Bitmap keyPanel=Bitmap.createBitmap(960,BrowserPanel.KEY_H,Bitmap.Config.ARGB_8888);
    private final Canvas webCanvas=new Canvas(webPanel), appCanvas=new Canvas(appPanel), keyCanvas=new Canvas(keyPanel);
    private static final class Hit { final int window; final float x,y,depth; Hit(int w,float x,float y,float d){window=w;this.x=x;this.y=y;depth=d;} }
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Bitmap panel=Bitmap.createBitmap(960,540,Bitmap.Config.ARGB_8888); private final Canvas panelCanvas=new Canvas(panel);
    private static final int COLS=24,ROWS=8;
    private final float[] mesh=new float[(COLS+1)*(ROWS+1)*2]; private final boolean[] wasPinch={true,true};
    private final int[][] bones={{0,1},{1,2},{2,3},{3,4},{0,5},{5,6},{6,7},{7,8},{5,9},{9,10},{10,11},{11,12},{9,13},{13,14},{14,15},{15,16},{13,17},{17,18},{18,19},{19,20},{17,0}};
    private final RectF[] buttons={new RectF(40,290,310,378),new RectF(345,290,615,378),new RectF(650,290,920,378),new RectF(40,398,310,486),new RectF(345,398,615,486),new RectF(650,398,920,486),new RectF(690,495,930,535),new RectF(40,495,245,535)};
    
    private final String[][] labels={{"CURVATURA / TAM.","TESTE DE MÃOS","RECENTRALIZAR","- DISTÂNCIA","+ DISTÂNCIA","MÉTRICAS"},{"- CURVATURA","+ CURVATURA","PLANO / CURVO","- TAMANHO","+ TAMANHO","VOLTAR"},{"TESTAR PINÇA","MOSTRAR MÃOS","RECENTRALIZAR","- DISTÂNCIA","+ DISTÂNCIA","VOLTAR"}};
    private int dockHover=-1; private boolean gesturesBlocked=true;
    private int page=0,dragId=-1; private boolean resizing=false; private float dragX,dragY,startSpan,startWidth;
    private long lastDraw,lastPanel,lastTap,lastInteractionFrame; private float fps; private int clicks,hover=-1; private long flash;
    private float halfW,halfH,focal,eye,shift;private float[] view=Math3.identity(), position=SpatialMath.zero();
    private final VirtualRoom room=new VirtualRoom();
    VRView(MainActivity a,Config c,Tracking t){super(a);activity=a;config=c;tracking=t;browser=new BrowserPanel(a);apps=new AndroidPanel(a);gaming=new GamingMode(a,apps,c);setFocusable(true);}
    void pauseBrowser(){gaming.stop();browser.suspend();if(apps.active())apps.release();resetGestures();}
    void resumeBrowser(){if(browserOpen)browser.resume();}
    void closeBrowser(){gaming.stop();apps.close();browser.close();}
    boolean exitBrowser(){if(settingsOpen){settingsOpen=false;resetGestures();lastPanel=0;return true;}if(!contentOpen())return false;closeWindow(focusedWindow);return true;}
    private boolean contentOpen(){return browserOpen||appsOpen;}
    private boolean isContent(int w){return w==WEB||w==APP;}
    private boolean isMax(int w){return maximized&&w==focusedWindow;}
    private boolean keyboardOpen(){return focusedWindow==APP?appsOpen&&apps.keyboardVisible():browserOpen&&browser.keyboardVisible();}
    private boolean fullAppContent(){return isMax(APP)&&appsOpen&&apps.active();}
    private void focusWindow(int w){if(!isContent(w)||focusedWindow==w)return;if(w==APP)browser.closeKeyboard();else apps.closeKeyboard();focusedWindow=w;lastPanel=0;}
    private void positionContent(){config.browserX=browserOpen&&appsOpen?-.48f*config.browserDistance:0;config.browserY=.45f*config.browserDistance/3.4f;config.appX=browserOpen&&appsOpen?.48f*config.appDistance:0;config.appY=.40f*config.appDistance/2.55f;config.keyboardX=0;config.keyboardY=-.65f*config.keyboardDistance/2.8f;}
    private void closeWindow(int w){if(w==WEB){browser.hide();browserOpen=false;}else if(w==APP){apps.hide();appsOpen=false;}if(focusedWindow==w){maximized=false;focusWindow(browserOpen?WEB:APP);}positionContent();resetGestures();lastPanel=0;}
    private void openBrowser(){settingsOpen=false;if(browserOpen){if(maximized&&focusedWindow!=WEB){maximized=false;focusWindow(WEB);resetGestures();return;}closeWindow(WEB);return;}browserOpen=true;maximized=false;focusWindow(WEB);positionContent();resetGestures();browser.open();lastPanel=0;}
    private void returnToApps(){if(!appsOpen)return;apps.returnToLauncher();focusWindow(APP);maximized=false;resetGestures();lastPanel=0;}
    boolean backInsideVr(){if(gaming.back()){resetGestures();lastPanel=0;return true;}if(settingsOpen)return exitBrowser();if(focusedWindow==APP&&appsOpen&&apps.active()){returnToApps();return true;}return exitBrowser();}
    private void openApps(){settingsOpen=false;if(appsOpen){if(maximized&&focusedWindow!=APP){maximized=false;focusWindow(APP);resetGestures();return;}if(apps.active()){returnToApps();return;}closeWindow(APP);return;}appsOpen=true;maximized=false;focusWindow(APP);positionContent();resetGestures();apps.open();lastPanel=0;}
    private void toggleMax(){if(!contentOpen())return;settingsOpen=false;maximized=!maximized;resetGestures();lastPanel=0;}
    private void toggleSettings(){settingsOpen=!settingsOpen;page=0;resetGestures();lastPanel=0;}
    private void dockAction(int t){if(t==6&&appsOpen&&apps.active()&&!settingsOpen){startGaming();return;}boolean full=fullAppContent()&&!settingsOpen;switch(t){case 0:if(full)returnToApps();else openBrowser();break;case 1:if(full)apps.click(320,125);else openApps();break;case 2:toggleSettings();break;case 3:center();break;case 4:toggleMax();break;case 5:activity.toggleViewLock();resetGestures();break;case 6:if(full)exitBrowser();else activity.cycleEnvironment();break;}lastPanel=0;}
    private void drawDock(Tracking.Frame f,boolean fresh){Canvas c=dockCanvas;c.drawColor(0xff172638);paint.setColor(0xff2e465b);c.drawRect(0,0,960,33,paint);
        String status="VR LAB 0.8.2  •  "+(activity.viewLocked()?"VISÃO FIXA":"VISÃO LIVRE")+(config.metrics?String.format(Locale.US,"  |  %.0f FPS   %.0f Hz",fps,fresh?f.hz:0):"")+(appsOpen&&apps.active()&&config.metrics?(hasWindowFocus()?"  |  FOCO VR":"  |  FOCO APP"):"");text(c,status+" | "+activity.environmentName()+" | "+activity.spatialStatus(),12,24,15,0xffd9e7ef,true);
        boolean full=fullAppContent()&&!settingsOpen;String[] names={full?"VOLTAR APP":browserOpen?"FECHAR WEB":"WEB",full?"TECLADO":appsOpen?(apps.active()?"APPS":"FECHAR APPS"):"APPS",settingsOpen?"VOLTAR":"AJUSTES","CENTRAR",maximized?"RESTAURAR":"TELA CHEIA",activity.viewLocked()?"DESTRAVAR":"FIXAR VISÃO",appsOpen&&apps.active()&&!settingsOpen?"JOGOS":"AMBIENTE"};
        for(int i=0;i<names.length;i++){float x=7+136*i;boolean enabled=i!=4||contentOpen();paint.setColor(!enabled?0xff263343:i==dockHover?0xff39769a:i==5&&activity.viewLocked()?0xff247f64:0xff30475e);c.drawRoundRect(x,DockLayout.BUTTON_TOP,x+130,DockLayout.BUTTON_BOTTOM,12,12,paint);paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));float sz=22;paint.setTextSize(sz);while(paint.measureText(names[i])>118&&sz>12){paint.setTextSize(--sz);}text(c,names[i],x+(130-paint.measureText(names[i]))/2,(DockLayout.BUTTON_TOP+DockLayout.BUTTON_BOTTOM)*.5f+sz*.35f,sz,enabled?Color.WHITE:0xff8797a7,true);}
    }
    private void startGaming(){if(gaming.start()){focusWindow(APP);maximized=false;settingsOpen=false;resetGestures();lastPanel=0;}}
    boolean gameKey(android.view.KeyEvent e){return gaming.key(e);}
    boolean gameMotion(android.view.MotionEvent e){return gaming.motion(e);}
    private void cancelWeb(){browser.cancel();apps.cancel();webHand=-1;gestureWindow=-1;}
    void resetGestures(){cancelWeb();wasPinch[0]=wasPinch[1]=true;dragId=-1;dragWindow=-1;resizeWindow=-1;resizing=false;lastInteractionFrame=tracking.latest.time;}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);long now=SystemClock.uptimeMillis();if(lastDraw>0){float instant=1000f/Math.max(1,now-lastDraw);fps=fps==0?instant:.94f*fps+.06f*instant;}lastDraw=now;
        view=activity.viewRotation();position=activity.viewPosition();Tracking.Frame frame=tracking.latest;boolean fresh=now-frame.time<250;if(fresh&&frame.aspect>0)cameraAspect=frame.aspect;fullGeom=null;
        // Android can move focus to the secondary display after an injected tap.
        // The resumed, visible VR host must keep processing its own hand input.
        boolean allow=AppInputRules.allowGestures(activity.gestureHostReady(),isShown()&&getWindowVisibility()==View.VISIBLE,hasWindowFocus(),appsOpen&&apps.active());
        if(gaming.active()){
            int n=config.stereo?2:1,w=getWidth()/n,h=getHeight();
            if(w>0&&h>0){gaming.update(frame,fresh,allow,activity.gameRotation(),w,h,now);if(gaming.active()){for(int i=0;i<n;i++){canvas.save();canvas.translate(i*w,0);canvas.clipRect(0,0,w,h);gaming.draw(canvas,w,h);canvas.restore();}postInvalidateOnAnimation();return;}}
            resetGestures();lastPanel=0;
        }
        if(allow){if(gesturesBlocked)resetGestures();gesturesBlocked=false;processGestures(frame,fresh,now);}else{if(!gesturesBlocked)resetGestures();gesturesBlocked=true;}
        fullGeom=null;if(now-lastPanel>85){drawDock(frame,fresh);if(settingsOpen)updatePanel(frame,fresh,now);if(contentOpen()&&!settingsOpen){if(browserOpen)updateWebPanel(WEB);if(appsOpen)updateWebPanel(APP);if(fullAppContent()){paint.setColor(Color.WHITE);paint.setAlpha(255);fullCanvas.drawBitmap(appPanel,fullSource,fullDest,paint);}if(keyboardOpen())browser.drawKeyboard(keyCanvas,config.keyboardDistance,config.keyboardCurve);}lastPanel=now;}
        int count=config.stereo?2:1;int w=getWidth()/count,h=getHeight();if(w<=0||h<=0)return;
        for(int i=0;i<count;i++){canvas.save();canvas.translate(i*w,0);canvas.clipRect(0,0,w,h);halfW=w/2f;halfH=h/2f;focal=(float)(halfH/Math.tan(Math.toRadians(config.fov/2)));eye=count==2?(i==0?-1:1)*config.ipd/2000f:0;shift=count==2?(i==0?-1:1)*config.lensShift*halfW:0;
            canvas.drawColor(Color.rgb(15,24,38));if(config.environment==3){if(!tracking.drawPreview(canvas,halfW,halfH,focal,activity.cameraFov(),paint))text(canvas,"CÂMERA INDISPONÍVEL",12,42,20,Color.WHITE,true);}else if(config.environment==0)drawRoom(canvas);else room.draw(canvas,paint,config.environment,view,position,eye,focal,halfW,halfH,shift,config.distortion);drawWindows(canvas);if(fresh)drawHands(canvas,frame,now);canvas.restore();}
        if(count==2){paint.setColor(Color.BLACK);paint.setStrokeWidth(2);canvas.drawLine(w,0,w,h,paint);}
        postInvalidateOnAnimation();
    }
    private float[] project(float[] p){return Math3.project(p[0],p[1],p[2],eye,focal,halfW,halfH,shift,config.distortion);}
    private float[] world(float x,float y,float z){return project(SpatialMath.camera(view,position,x,y,z));}
    private void segment(Canvas c,float x,float y,float z,float a,float b,float d){float[] u=SpatialMath.camera(view,position,x,y,z),v=SpatialMath.camera(view,position,a,b,d);if(u[2]>=-.08f&&v[2]>=-.08f)return;if(u[2]>=-.08f){float t=(-.081f-u[2])/(v[2]-u[2]);for(int i=0;i<3;i++)u[i]+=t*(v[i]-u[i]);}if(v[2]>=-.08f){float t=(-.081f-v[2])/(u[2]-v[2]);for(int i=0;i<3;i++)v[i]+=t*(u[i]-v[i]);}float[] p=project(u),q=project(v);if(p!=null&&q!=null)c.drawLine(p[0],p[1],q[0],q[1],paint);}
    private void drawRoom(Canvas c){paint.setStrokeWidth(1.5f);paint.setColor(Color.rgb(45,66,84));for(int i=-8;i<=8;i+=2){for(int j=-8;j<8;j+=2){segment(c,i,-1.4f,j,i,-1.4f,j+2);segment(c,j,-1.4f,i,j+2,-1.4f,i);}}paint.setColor(Color.rgb(67,100,125));paint.setStrokeWidth(2);for(int i=-8;i<=8;i+=2){segment(c,i,-1.4f,-8,i,2.5f,-8);segment(c,-8,-1.4f,i,-8,2.5f,i);segment(c,8,-1.4f,i,8,2.5f,i);segment(c,i,-1.4f,8,i,2.5f,8);}}
    private void updatePanel(Tracking.Frame frame,boolean fresh,long now){Canvas c=panelCanvas;
        // Fully opaque texture: no lateral alpha fade or transparent mesh edges.
        c.drawColor(0xff192638);paint.setAlpha(255);paint.setShader(null);paint.setColor(0xff23384e);c.drawRect(0,0,960,98,paint);
        paint.setColor(0xff64849e);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);c.drawRect(3,3,957,537,paint);paint.setStyle(Paint.Style.FILL);
        text(c,"VR LAB  /  "+(page==0?"INÍCIO":page==1?"AJUSTES":"MÃOS"),36,65,43,Color.WHITE,true);
        text(c,"AJUSTES",700,63,23,0xffb1cde0,false);
        text(c,String.format(Locale.US,"%.2f m    |    %.2f m largura    |    curva %.0f°",config.distance,config.width,config.curvature),40,149,32,0xffe2ebf3,false);
        if(config.metrics)text(c,String.format(Locale.US,"TELA %.0f FPS  |  MÃOS %.0f Hz  |  PROCESS. %.0f ms",fps,fresh?frame.hz:0,fresh?frame.processingMs:0),40,197,27,0xff8ce5bd,false);
        else text(c,"Painel virtual • espaço 3D",40,197,27,0xffb2c7da,false);
        text(c,page==2?tracking.status+"  •  mãos: "+(fresh?frame.hands.length:0)+"  •  pinças: "+clicks:"Ajuste a distância, tamanho e curvatura",40,240,25,Color.WHITE,false);
        text(c,"Calibrar: ajustes completos fora do headset",40,270,20,0xffb1c6d8,false);
        for(int i=0;i<buttons.length;i++){RectF r=buttons[i];if(i==7&&page!=0)continue;String label=i==6?"ATUALIZAÇÕES":i==7?"CALIBRAR":labels[page][i];paint.setColor(page==2&&i==0&&now<flash?0xff247f64:i==hover?0xff39769a:0xff30475e);c.drawRoundRect(r,12,12,paint);paint.setTextSize(i>=6?18:24);paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));float x=r.centerX()-paint.measureText(label)/2;text(c,label,x,r.centerY()+(i>=6?6:9),i>=6?18:24,Color.WHITE,true);}
        text(c,"V0.8.2  •  "+activity.updateStatus(),page==0?258:40,522,18,0xffb1c6d8,false);
    }
    private void text(Canvas c,String s,float x,float y,float size,int color,boolean bold){paint.setColor(color);paint.setTextSize(size);paint.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));c.drawText(s,x,y,paint);}
    private void headerButton(Canvas c,float x,float w,String label){paint.setColor(0xff30475e);c.drawRoundRect(x,20,x+w,84,8,8,paint);paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));paint.setTextSize(23);text(c,label,x+(w-paint.measureText(label))/2,61,23,Color.WHITE,true);}
    private void updateWebPanel(int w){Canvas c=w==APP?appCanvas:webCanvas;c.drawColor(0xff192638);paint.setColor(w==focusedWindow?0xff31536a:0xff23384e);c.drawRect(0,0,960,98,paint);text(c,w==APP?"APPS ANDROID":"NAVEGADOR",28,60,36,Color.WHITE,true);text(c,String.format(Locale.US,isMax(w)?"%.2f m  •  MAX.":"%.2f m  •  MOVER",depth(w)),315,60,23,0xffb1cde0,false);if(isMax(w)){headerButton(c,600,214,"RESTAURAR");}else{headerButton(c,600,104,"− dist.");headerButton(c,710,104,"+ dist.");}headerButton(c,820,128,"FECHAR");if(w==APP)apps.draw(c);else browser.draw(c);}
    private boolean visible(int w){if(w==DOCK)return true;if(w==MENU)return settingsOpen;if(settingsOpen)return false;if(w==KEYBOARD)return keyboardOpen();return (!maximized||w==focusedWindow)&&(w==WEB&&browserOpen||w==APP&&appsOpen);}
    private boolean headRelative(int w){return w==DOCK||w==MENU||isMax(w)||w==KEYBOARD&&maximized;}
    private float eyeAspect(){return Math.max(.25f,getWidth()/(float)(config.stereo?2:1)/Math.max(1,getHeight()));}
    private float[] fullGeometry(){if(fullGeom==null)fullGeom=DockLayout.full(config.fov,eyeAspect(),activity.cameraFov(),cameraAspect,aspect(focusedWindow),focusedWindow==APP?config.appCurve:config.browserCurve,keyboardOpen(),config.dockScale,config.fullscreenScale);return fullGeom;}
    private float width(int w){if(w==DOCK)return DockLayout.dockWidth(config.fov,eyeAspect(),activity.cameraFov(),cameraAspect,config.dockScale);if(w==MENU)return config.width;if(isContent(w))return isMax(w)?fullGeometry()[0]:w==APP?config.appWidth:config.browserWidth;return maximized?Math.min(config.keyboardWidth,config.keyboardDistance*DockLayout.keyWidthRatio(config.fov,eyeAspect(),activity.cameraFov(),cameraAspect,config.dockScale)):config.keyboardWidth;}
    private float depth(int w){if(w==DOCK)return DockLayout.DEPTH;if(w==MENU)return config.distance;if(isContent(w))return isMax(w)?fullGeometry()[1]:w==APP?config.appDistance:config.browserDistance;return config.keyboardDistance;}
    private float cx(int w){if(w==DOCK||w==MENU)return 0;if(isContent(w))return isMax(w)?0:w==APP?config.appX:config.browserX;return maximized?0:config.keyboardX;}
    private float cy(int w){if(w==DOCK)return DockLayout.dockY(config.fov,eyeAspect(),activity.cameraFov(),cameraAspect,config.dockScale);if(w==MENU)return .30f;if(isContent(w))return isMax(w)?fullGeometry()[3]:w==APP?config.appY:config.browserY;return maximized?DockLayout.keyCenterRatio(config.fov,eyeAspect(),activity.cameraFov(),cameraAspect,config.dockScale,width(KEYBOARD)/config.keyboardDistance)*config.keyboardDistance:config.keyboardY;}
    private float curve(int w){if(w==DOCK)return 18;if(w==MENU)return config.curvature;if(isContent(w))return isMax(w)?fullGeometry()[4]:w==APP?config.appCurve:config.browserCurve;return config.keyboardCurve;}
    private int height(int w){return w==DOCK?DockLayout.H:w==KEYBOARD?BrowserPanel.KEY_H:w==APP&&fullAppContent()?AndroidPanel.H:540;}
    private float aspect(int w){return height(w)/960f;}
    private int offsetY(int w){return w==APP&&fullAppContent()?AndroidPanel.TOP:0;}
    private boolean movable(int w){return isContent(w)&&!isMax(w)||w==KEYBOARD&&!maximized;}
    private void setWidth(int w,float x){x=Math3.clamp(x,w==MENU?.7f:1f,w==MENU?3f:3.4f);if(w==MENU)config.width=x;else if(w==APP)config.appWidth=x;else if(w==WEB)config.browserWidth=x;else if(w==KEYBOARD)config.keyboardWidth=x;}
    private void move(int w,float x,float y){if(!movable(w))return;float d=depth(w);x=Math3.clamp(x,-d*.9f,d*.9f);y=Math3.clamp(y,-d*.6f,d*.6f);if(w==APP){config.appX=x;config.appY=y;}else if(w==WEB){config.browserX=x;config.browserY=y;}else{config.keyboardX=x;config.keyboardY=y;}}
    private void distance(int w,float delta){if(w==DOCK||isMax(w))return;float d=depth(w);float next=Math3.clamp(d+delta,w==MENU?1f:1.5f,w==MENU?10f:isContent(w)?8f:6f);float x=cx(w)*next/d,y=cy(w)*next/d;if(w==MENU)config.distance=next;else if(w==APP)config.appDistance=next;else if(w==WEB)config.browserDistance=next;else config.keyboardDistance=next;move(w,x,y);lastPanel=0;}
    private float[] panelPoint(int w,float u,float v){return PanelGeometry.point(u,v,width(w),depth(w),cx(w),cy(w),curve(w),aspect(w));}
    private float[] uv(int w,float[] dir){float[] ray=headRelative(w)?Math3.vec(view,dir[0],dir[1],dir[2]):dir;return PanelGeometry.hitFrom(headRelative(w)?SpatialMath.zero():position,ray,width(w),depth(w),cx(w),cy(w),curve(w),aspect(w));}
    private float[] screenPoint(int w,float[] pos){return headRelative(w)?project(pos):world(pos[0],pos[1],pos[2]);}
    private Hit hitWindow(int w,float[] dir){float[] p=uv(w,dir);if(p==null||p[0]<0||p[0]>1||p[1]<0||p[1]>1)return null;return new Hit(w,p[0]*960,p[1]*height(w)+offsetY(w),-panelPoint(w,p[0],p[1])[2]);}
    // Dock is always drawn last and has matching hit priority. Keyboard above maximized content.
    private Hit nearest(float[] dir){Hit d=hitWindow(DOCK,dir);if(d!=null)return d;if(visible(KEYBOARD)){Hit k=hitWindow(KEYBOARD,dir);if(k!=null)return k;}Hit best=null;for(int w:new int[]{MENU,WEB,APP,KEYBOARD}){if(!visible(w))continue;Hit h=hitWindow(w,dir);if(h!=null&&(best==null||depth(w)<depth(best.window)||(depth(w)==depth(best.window)&&w>best.window)))best=h;}return best;}
    private void drawWindows(Canvas c){int[] order={MENU,WEB,APP,KEYBOARD};for(int i=0;i<order.length;i++)for(int j=i+1;j<order.length;j++)if(depth(order[j])>depth(order[i])||(depth(order[j])==depth(order[i])&&order[j]<order[i])){int k=order[i];order[i]=order[j];order[j]=k;}for(int w:order)if(visible(w)&&w!=KEYBOARD)drawPanel(c,w);if(visible(KEYBOARD))drawPanel(c,KEYBOARD);drawPanel(c,DOCK);}
    private void drawPanel(Canvas c,int w){int index=0;for(int j=0;j<=ROWS;j++)for(int i=0;i<=COLS;i++){float[] p=screenPoint(w,panelPoint(w,i/(float)COLS,j/(float)ROWS));if(p==null)return;mesh[index++]=p[0];mesh[index++]=p[1];}paint.setColor(Color.WHITE);paint.setAlpha(255);c.drawBitmapMesh(w==DOCK?dock:w==MENU?panel:w==WEB?webPanel:w==APP?(fullAppContent()?fullApp:appPanel):keyPanel,COLS,ROWS,mesh,0,null,0,paint);}
    private float[] ray(float x,float y,float aspect){float t=(float)Math.tan(Math.toRadians(activity.cameraFov()/2))*(config.environment==3?config.cameraZoom:1f);return new float[]{(2*(x+config.cameraX)-1)*t,(1-2*(y+config.cameraY))*t/aspect,-1};}
    private float[] landmark(Tracking.Hand h,int i,Tracking.Frame frame,long now){float ms=Math.min(config.prediction,Math.max(0,now-frame.time+config.prediction*.5f));float[] p=h.points[i],v=h.velocity[i];return new float[]{p[0]+v[0]*ms,p[1]+v[1]*ms,p[2]+v[2]*ms};}
    // Monocular depth is approximate: infer wrist distance from apparent palm size.
    private float[] handPoint(Tracking.Hand h,int i,Tracking.Frame frame,long now){float[] p=landmark(h,i,frame,now),r=ray(p[0],p[1],frame.aspect);float[] a=h.points[0],b=h.points[9];float span=(float)Math.hypot(a[0]-b[0],(a[1]-b[1])/frame.aspect);float t=(float)Math.tan(Math.toRadians(activity.cameraFov()/2));float depth=Math3.clamp(.085f/Math.max(.03f,span*2*t),.25f,1.2f);float d=Math3.clamp(depth+(p[2]-a[2])*depth*1.2f,.18f,1.5f);return new float[]{r[0]*d,r[1]*d,-d};}
    private float[] direction(Tracking.Hand h,Tracking.Frame frame,long now){float[] p=landmark(h,8,frame,now),r=ray(p[0],p[1],frame.aspect);return Math3.vec(Math3.transpose(view),r[0],r[1],r[2]);}
    void center(){activity.recenter();view=activity.viewRotation();position=activity.viewPosition();positionContent();resetGestures();lastPanel=0;}
    private void action(int target,long now){if(target==7&&page==0){activity.settings();return;}if(target==6){activity.openUpdates();lastPanel=0;return;}if(page==0){switch(target){case 0:page=1;break;case 1:page=2;break;case 2:center();break;case 3:distance(MENU,-.25f);break;case 4:distance(MENU,.25f);break;case 5:config.metrics=!config.metrics;break;}}else if(page==1){switch(target){case 0:config.curvature=Math3.clamp(config.curvature-10,0,100);break;case 1:config.curvature=Math3.clamp(config.curvature+10,0,100);break;case 2:config.curvature=config.curvature>0?0:45;break;case 3:config.width=Math3.clamp(config.width-.15f,.7f,3);break;case 4:config.width=Math3.clamp(config.width+.15f,.7f,3);break;case 5:page=0;break;}}else{switch(target){case 0:clicks++;flash=now+350;break;case 1:config.showHands=!config.showHands;break;case 2:center();break;case 3:distance(MENU,-.25f);break;case 4:distance(MENU,.25f);break;case 5:page=0;break;}}lastPanel=0;}
    private int target(Hit h){if(h==null)return NONE;float x=h.x,y=h.y;if(h.window==DOCK)return DockLayout.button(x,y);if(h.window==MENU){for(int i=0;i<buttons.length;i++){if(i==7&&page!=0)continue;if(buttons[i].contains(x,y))return i;}return NONE;}
        if(isContent(h.window)){if(h.window==APP&&fullAppContent())return apps.content(x,y)?WEB_CONTENT:NONE;if(y>=20&&y<=84){if(x>=820&&x<=948)return CLOSE_WEB;if(isMax(h.window)&&x>=600&&x<=814)return 17;if(x>=710&&x<=814)return FAR_WEB;if(x>=600&&x<=704)return NEAR_WEB;}if(y<98)return movable(h.window)?DRAG:NONE;if(h.window==APP){if(apps.content(x,y))return WEB_CONTENT;return WEB_CHROME;}if(browser.chrome(x,y))return WEB_CHROME;if(browser.content(x,y))return WEB_CONTENT;return NONE;}
        if(y<56){if(y>=7&&y<=49){if(x>=842&&x<=952)return CLOSE_KEY;if(x>=746&&x<=836)return FAR_KEY;if(x>=650&&x<=740)return NEAR_KEY;}return movable(KEYBOARD)?DRAG:NONE;}return (focusedWindow==APP?browser.externalKeyArea(x,y):browser.keyArea(x,y))?KEY:NONE;
    }
    private void activate(Hit h,int target,long now){if(h.window==DOCK){dockAction(target);return;}if(h.window==MENU){action(target,now);return;}if(isContent(h.window))focusWindow(h.window);switch(target){case WEB_CHROME:if(h.window==APP){if(apps.active()&&h.y>=103&&h.y<151&&h.x<264)returnToApps();else apps.click(h.x,h.y);}else browser.click(h.x,h.y);break;case CLOSE_WEB:closeWindow(h.window);break;case 17:toggleMax();break;case NEAR_WEB:distance(h.window,-.25f);break;case FAR_WEB:distance(h.window,.25f);break;case KEY:if(focusedWindow==APP)browser.externalKeyboardClick(h.x,h.y,apps::key);else browser.keyboardClick(h.x,h.y);break;case CLOSE_KEY:if(focusedWindow==APP)apps.closeKeyboard();else browser.closeKeyboard();break;case NEAR_KEY:distance(KEYBOARD,-.25f);break;case FAR_KEY:distance(KEYBOARD,.25f);break;default:break;}lastPanel=0;}
    private void processGestures(Tracking.Frame f,boolean fresh,long now){
        hover=-1;dockHover=-1;if(!fresh){cancelWeb();dragId=-1;dragWindow=-1;resizeWindow=-1;resizing=false;wasPinch[0]=wasPinch[1]=true;return;}
        Tracking.Hand[] byId=new Tracking.Hand[2];float[][] dirs=new float[2][];Hit[] hits=new Hit[2];int[] targets={NONE,NONE};
        for(Tracking.Hand h:f.hands){byId[h.id]=h;dirs[h.id]=direction(h,f,now);hits[h.id]=nearest(dirs[h.id]);targets[h.id]=target(hits[h.id]);if(hits[h.id]!=null&&hits[h.id].window==MENU&&targets[h.id]>=0)hover=targets[h.id];if(hits[h.id]!=null&&hits[h.id].window==DOCK&&targets[h.id]>=0)dockHover=targets[h.id];}
        if(f.time==lastInteractionFrame)return;lastInteractionFrame=f.time;
        boolean both=byId[0]!=null&&byId[1]!=null&&byId[0].pinch&&byId[1].pinch;
        if(resizing&&!both){resizing=false;resizeWindow=-1;dragId=-1;dragWindow=-1;syncPinches(byId);return;}
        int shared=hits[0]!=null&&hits[1]!=null&&hits[0].window==hits[1].window?hits[0].window:-1;
        // Two hands on the same window. Never hijack two keyboard key clicks or a web scroll.
        boolean eligible=shared>=0&&movable(shared)&&(targets[0]==DRAG||targets[0]==NONE)&&(targets[1]==DRAG||targets[1]==NONE);
        int resizeCandidate=resizing?resizeWindow:dragId>=0&&shared==dragWindow&&eligible?dragWindow:eligible?shared:-1;
        if(both&&webHand<0&&resizeCandidate>=0&&(resizing||!wasPinch[0]||!wasPinch[1])){
            float[] a=PanelGeometry.planeFrom(position,dirs[0],depth(resizeCandidate)),b=PanelGeometry.planeFrom(position,dirs[1],depth(resizeCandidate));
            if(a!=null&&b!=null){float span=(float)Math.hypot(a[0]-b[0],a[1]-b[1]);if(!resizing&&span>.10f){resizing=true;resizeWindow=resizeCandidate;startSpan=span;startWidth=width(resizeWindow);dragId=-1;dragWindow=-1;}if(resizing){setWidth(resizeWindow,startWidth*span/startSpan);lastPanel=0;}}
        }else if(webHand>=0){int i=webHand;if(byId[i]==null)cancelWeb();else if(!byId[i].pinch){if(gestureWindow==APP)apps.up();else browser.up();webHand=-1;gestureWindow=-1;}else if(hits[i]==null||hits[i].window!=gestureWindow)cancelWeb();else if(gestureWindow==APP)apps.move(hits[i].x,hits[i].y);else browser.move(hits[i].x,hits[i].y);
        }else if(dragId>=0){int i=dragId;float[] plane=dirs[i]==null?null:PanelGeometry.planeFrom(position,dirs[i],depth(dragWindow));if(byId[i]==null||!byId[i].pinch||plane==null){dragId=-1;dragWindow=-1;}else move(dragWindow,plane[0]+dragX,plane[1]+dragY);
        }else{for(int i=0;i<2;i++){Tracking.Hand h=byId[i];Hit hit=hits[i];if(h==null||hit==null||!h.pinch||wasPinch[i])continue;int t=targets[i];if(t>=0){activate(hit,t,now);break;}if(t==WEB_CONTENT){focusWindow(hit.window);if(hit.window==APP){if(apps.down(hit.x,hit.y)){webHand=i;gestureWindow=APP;}}else{browser.down(hit.x,hit.y);webHand=i;gestureWindow=WEB;}break;}if(t==DRAG){if(isContent(hit.window))focusWindow(hit.window);float[] plane=PanelGeometry.planeFrom(position,dirs[i],depth(hit.window));if(plane!=null){dragId=i;dragWindow=hit.window;dragX=cx(dragWindow)-plane[0];dragY=cy(dragWindow)-plane[1];lastPanel=0;break;}}}}
        syncPinches(byId);
    }
    private void syncPinches(Tracking.Hand[] byId){for(int i=0;i<2;i++)wasPinch[i]=byId[i]==null||byId[i].pinch;}
    private void drawHands(Canvas c,Tracking.Frame f,long now){for(Tracking.Hand h:f.hands){float[][] projected=new float[21][];for(int i=0;i<21;i++)projected[i]=project(handPoint(h,i,f,now));paint.setColor(h.pinch?0xfff8cf77:0xff72e2c5);paint.setStrokeWidth(2.5f);if(config.showHands){for(int[] b:bones){float[] a=projected[b[0]],d=projected[b[1]];if(a!=null&&d!=null)c.drawLine(a[0],a[1],d[0],d[1],paint);}for(float[] p:projected)if(p!=null)c.drawCircle(p[0],p[1],3.2f,paint);}
        Hit hit=nearest(direction(h,f,now));if(hit!=null){float[] pos=panelPoint(hit.window,hit.x/960,(hit.y-offsetY(hit.window))/height(hit.window));float[] end=screenPoint(hit.window,pos),tip=projected[8];if(end!=null){if(tip!=null)c.drawLine(tip[0],tip[1],end[0],end[1],paint);paint.setStyle(Paint.Style.STROKE);c.drawCircle(end[0],end[1],7,paint);paint.setStyle(Paint.Style.FILL);}}}}
    @Override public boolean onTouchEvent(MotionEvent e){if(gaming.active()){if(e.getAction()==MotionEvent.ACTION_UP){int w=getWidth()/(config.stereo?2:1);if(w>0)gaming.touch(e.getX()%w,e.getY(),w,getHeight(),SystemClock.uptimeMillis());}return true;}if(e.getAction()==MotionEvent.ACTION_UP){long now=SystemClock.uptimeMillis();if(now-lastTap<400){lastTap=0;activity.settings();}else lastTap=now;performClick();return true;}return true;}
    @Override public boolean performClick(){super.performClick();return true;}
}
