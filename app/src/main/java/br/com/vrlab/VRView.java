package br.com.vrlab;

import android.graphics.*;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.util.Locale;

final class VRView extends View {
    private final MainActivity activity; private final Config config; private final Tracking tracking;
    private final BrowserPanel browser; private int webHand=-1;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Bitmap panel=Bitmap.createBitmap(960,540,Bitmap.Config.ARGB_8888); private final Canvas panelCanvas=new Canvas(panel);
    private static final int COLS=24,ROWS=8;
    private final float[] mesh=new float[(COLS+1)*(ROWS+1)*2]; private final boolean[] wasPinch=new boolean[2];
    private final int[][] bones={{0,1},{1,2},{2,3},{3,4},{0,5},{5,6},{6,7},{7,8},{5,9},{9,10},{10,11},{11,12},{9,13},{13,14},{14,15},{15,16},{13,17},{17,18},{18,19},{19,20},{17,0}};
    private final RectF[] buttons={new RectF(40,290,310,378),new RectF(345,290,615,378),new RectF(650,290,920,378),new RectF(40,398,310,486),new RectF(345,398,615,486),new RectF(650,398,920,486),new RectF(690,495,930,535),new RectF(40,495,245,535)};
    private final RectF dragBar=new RectF(28,16,932,94);
    private final String[][] labels={{"AJUSTES VR","TESTE DE MÃOS","RECENTRALIZAR","- DISTÂNCIA","+ DISTÂNCIA","MÉTRICAS"},{"- CURVATURA","+ CURVATURA","PLANO / CURVO","- TAMANHO","+ TAMANHO","VOLTAR"},{"TESTAR PINÇA","MOSTRAR MÃOS","RECENTRALIZAR","- DISTÂNCIA","+ DISTÂNCIA","VOLTAR"}};
    private int page=0,dragId=-1; private boolean resizing=false; private float dragX,dragY,startSpan,startWidth;
    private long lastDraw,lastPanel,lastTap,lastInteractionFrame; private float fps; private int clicks,hover=-1; private long flash;
    private float halfW,halfH,focal,eye,shift;private float[] view=Math3.identity();
    VRView(MainActivity a,Config c,Tracking t){super(a);activity=a;config=c;tracking=t;browser=new BrowserPanel(a);setFocusable(true);}
    void pauseBrowser(){browser.suspend();resetGestures();}
    void resumeBrowser(){if(page==3)browser.resume();}
    void closeBrowser(){browser.close();}
    boolean exitBrowser(){if(page!=3)return false;browser.hide();page=0;resetGestures();lastPanel=0;return true;}
    private void openBrowser(){page=3;resetGestures();browser.open();lastPanel=0;}
    private void cancelWeb(){browser.cancel();webHand=-1;}
    void resetGestures(){cancelWeb();wasPinch[0]=wasPinch[1]=true;dragId=-1;resizing=false;lastInteractionFrame=tracking.latest.time;}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);long now=SystemClock.uptimeMillis();if(lastDraw>0){float instant=1000f/Math.max(1,now-lastDraw);fps=fps==0?instant:.94f*fps+.06f*instant;}lastDraw=now;
        view=activity.viewRotation();Tracking.Frame frame=tracking.latest;boolean fresh=now-frame.time<250;if(hasWindowFocus())processGestures(frame,fresh,now);else resetGestures();if(now-lastPanel>85){updatePanel(frame,fresh,now);lastPanel=now;}
        int count=config.stereo?2:1;int w=getWidth()/count,h=getHeight();if(w<=0||h<=0)return;
        for(int i=0;i<count;i++){canvas.save();canvas.translate(i*w,0);canvas.clipRect(0,0,w,h);halfW=w/2f;halfH=h/2f;focal=(float)(halfH/Math.tan(Math.toRadians(config.fov/2)));eye=count==2?(i==0?-1:1)*config.ipd/2000f:0;shift=count==2?(i==0?-1:1)*config.lensShift*halfW:0;
            canvas.drawColor(Color.rgb(15,24,38));drawRoom(canvas);drawPanel(canvas);if(fresh)drawHands(canvas,frame,now);canvas.restore();}
        if(count==2){paint.setColor(Color.BLACK);paint.setStrokeWidth(2);canvas.drawLine(w,0,w,h,paint);}
        postInvalidateOnAnimation();
    }
    private float[] project(float[] p){return Math3.project(p[0],p[1],p[2],eye,focal,halfW,halfH,shift,config.distortion);}
    private float[] world(float x,float y,float z){return project(Math3.vec(view,x,y,z));}
    private void segment(Canvas c,float x,float y,float z,float a,float b,float d){float[] u=Math3.vec(view,x,y,z),v=Math3.vec(view,a,b,d);if(u[2]>=-.08f&&v[2]>=-.08f)return;if(u[2]>=-.08f){float t=(-.081f-u[2])/(v[2]-u[2]);for(int i=0;i<3;i++)u[i]+=t*(v[i]-u[i]);}if(v[2]>=-.08f){float t=(-.081f-v[2])/(u[2]-v[2]);for(int i=0;i<3;i++)v[i]+=t*(u[i]-v[i]);}float[] p=project(u),q=project(v);if(p!=null&&q!=null)c.drawLine(p[0],p[1],q[0],q[1],paint);}
    private void drawRoom(Canvas c){paint.setStrokeWidth(1.5f);paint.setColor(Color.rgb(45,66,84));for(int i=-8;i<=8;i+=2){for(int j=-8;j<8;j+=2){segment(c,i,-1.4f,j,i,-1.4f,j+2);segment(c,j,-1.4f,i,j+2,-1.4f,i);}}paint.setColor(Color.rgb(67,100,125));paint.setStrokeWidth(2);for(int i=-8;i<=8;i+=2){segment(c,i,-1.4f,-8,i,2.5f,-8);segment(c,-8,-1.4f,i,-8,2.5f,i);segment(c,8,-1.4f,i,8,2.5f,i);segment(c,i,-1.4f,8,i,2.5f,8);}}
    private void updatePanel(Tracking.Frame frame,boolean fresh,long now){Canvas c=panelCanvas;
        // Fully opaque texture: no lateral alpha fade or transparent mesh edges.
        c.drawColor(0xff192638);paint.setAlpha(255);paint.setShader(null);paint.setColor(0xff23384e);c.drawRect(0,0,960,98,paint);
        paint.setColor(0xff64849e);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);c.drawRect(3,3,957,537,paint);paint.setStyle(Paint.Style.FILL);
        text(c,"VR LAB  /  "+(page==0?"INÍCIO":page==1?"AJUSTES":page==2?"MÃOS":"NAVEGADOR"),36,65,43,Color.WHITE,true);
        if(page==3){text(c,"SEGURE PARA MOVER",520,63,21,0xffb1cde0,false);paint.setColor(0xff30475e);c.drawRoundRect(795,20,948,84,8,8,paint);text(c,"VOLTAR",824,61,23,Color.WHITE,true);browser.draw(c);return;}
        text(c,dragId>=0?"MOVENDO":resizing?"REDIMENSIONANDO":"SEGURE AQUI",700,63,23,0xffb1cde0,false);
        text(c,String.format(Locale.US,"%.2f m    |    %.2f m largura    |    curva %.0f°",config.distance,config.width,config.curvature),40,149,32,0xffe2ebf3,false);
        if(config.metrics)text(c,String.format(Locale.US,"TELA %.0f FPS  |  MÃOS %.0f Hz  |  PROCESS. %.0f ms",fps,fresh?frame.hz:0,fresh?frame.processingMs:0),40,197,27,0xff8ce5bd,false);
        else text(c,"Painel virtual • espaço 3D",40,197,27,0xffb2c7da,false);
        text(c,page==2?tracking.status+"  •  mãos: "+(fresh?frame.hands.length:0)+"  •  pinças: "+clicks:"Pinça na barra: mover  •  Duas pinças: redimensionar",40,240,25,Color.WHITE,false);
        text(c,"Duplo toque na tela: calibração das lentes",40,270,20,0xffb1c6d8,false);
        for(int i=0;i<buttons.length;i++){RectF r=buttons[i];if(i==7&&page!=0)continue;String label=i==6?"ATUALIZAÇÕES":i==7?"NAVEGADOR":labels[page][i];paint.setColor(page==2&&i==0&&now<flash?0xff247f64:i==hover?0xff39769a:0xff30475e);c.drawRoundRect(r,12,12,paint);paint.setTextSize(i>=6?18:24);paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));float x=r.centerX()-paint.measureText(label)/2;text(c,label,x,r.centerY()+(i>=6?6:9),i>=6?18:24,Color.WHITE,true);}
        text(c,"V0.3.0  •  "+activity.updateStatus(),page==0?258:40,522,18,0xffb1c6d8,false);
    }
    private void text(Canvas c,String s,float x,float y,float size,int color,boolean bold){paint.setColor(color);paint.setTextSize(size);paint.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));c.drawText(s,x,y,paint);}
    private float[] panelPoint(float u,float v){return PanelGeometry.point(u,v,config.width,config.distance,config.panelX,config.panelY,config.curvature);}
    private void drawPanel(Canvas c){int index=0;for(int j=0;j<=ROWS;j++)for(int i=0;i<=COLS;i++){float[] pos=panelPoint(i/(float)COLS,j/(float)ROWS);float[] p=world(pos[0],pos[1],pos[2]);if(p==null)return;mesh[index++]=p[0];mesh[index++]=p[1];}paint.setColor(Color.WHITE);paint.setAlpha(255);c.drawBitmapMesh(panel,COLS,ROWS,mesh,0,null,0,paint);}
    private float[] ray(float x,float y,float aspect){float t=(float)Math.tan(Math.toRadians(config.cameraFov/2));return new float[]{(2*(x+config.cameraX)-1)*t,(1-2*(y+config.cameraY))*t/aspect,-1};}
    private float[] landmark(Tracking.Hand h,int i,Tracking.Frame frame,long now){float ms=Math.min(config.prediction,Math.max(0,now-frame.time+config.prediction*.5f));float[] p=h.points[i],v=h.velocity[i];return new float[]{p[0]+v[0]*ms,p[1]+v[1]*ms,p[2]+v[2]*ms};}
    // Monocular depth is approximate: infer wrist distance from apparent palm size.
    private float[] handPoint(Tracking.Hand h,int i,Tracking.Frame frame,long now){float[] p=landmark(h,i,frame,now),r=ray(p[0],p[1],frame.aspect);float[] a=h.points[0],b=h.points[9];float span=(float)Math.hypot(a[0]-b[0],(a[1]-b[1])/frame.aspect);float t=(float)Math.tan(Math.toRadians(config.cameraFov/2));float depth=Math3.clamp(.085f/Math.max(.03f,span*2*t),.25f,1.2f);float d=Math3.clamp(depth+(p[2]-a[2])*depth*1.2f,.18f,1.5f);return new float[]{r[0]*d,r[1]*d,-d};}
    private float[] direction(Tracking.Hand h,Tracking.Frame frame,long now){float[] p=landmark(h,8,frame,now),r=ray(p[0],p[1],frame.aspect);return Math3.vec(Math3.transpose(view),r[0],r[1],r[2]);}
    private float[] hit(Tracking.Hand h,Tracking.Frame frame,long now){float[] p=PanelGeometry.hit(direction(h,frame,now),config.width,config.distance,config.panelX,config.panelY,config.curvature);return p==null?null:new float[]{p[0]*960,p[1]*540};}
    void center(){activity.recenter();config.panelX=0;config.panelY=.05f;dragId=-1;resizing=false;}
    private void action(int target,long now){if(target==7&&page==0){openBrowser();return;}if(target==8&&page==3){exitBrowser();return;}if(target==6){activity.openUpdates();lastPanel=0;return;}if(page==0){switch(target){case 0:page=1;break;case 1:page=2;break;case 2:center();break;case 3:distance(-.25f);break;case 4:distance(.25f);break;case 5:config.metrics=!config.metrics;break;}}else if(page==1){switch(target){case 0:config.curvature=Math3.clamp(config.curvature-10,0,100);break;case 1:config.curvature=Math3.clamp(config.curvature+10,0,100);break;case 2:config.curvature=config.curvature>0?0:45;break;case 3:config.width=Math3.clamp(config.width-.15f,.7f,3);break;case 4:config.width=Math3.clamp(config.width+.15f,.7f,3);break;case 5:page=0;break;}}else{switch(target){case 0:clicks++;flash=now+350;break;case 1:config.showHands=!config.showHands;break;case 2:center();break;case 3:distance(-.25f);break;case 4:distance(.25f);break;case 5:page=0;break;}}lastPanel=0;}
    private void distance(float delta){config.distance=Math3.clamp(config.distance+delta,1,10);}
    private boolean onPanel(float[] p){return p!=null&&p[0]>=0&&p[0]<=960&&p[1]>=0&&p[1]<=540;}
    private void processGestures(Tracking.Frame f,boolean fresh,long now){
        hover=-1;if(!fresh){cancelWeb();dragId=-1;resizing=false;wasPinch[0]=wasPinch[1]=true;return;}
        Tracking.Hand[] byId=new Tracking.Hand[2];float[][] hits=new float[2][],planes=new float[2][];
        int[] targets={-1,-1};for(Tracking.Hand h:f.hands){byId[h.id]=h;hits[h.id]=hit(h,f,now);planes[h.id]=PanelGeometry.plane(direction(h,f,now),config.distance);float[] p=hits[h.id];if(p!=null){if(page==3){if(p[0]>=795&&p[0]<=948&&p[1]>=20&&p[1]<=84)targets[h.id]=8;else if(browser.chrome(p[0],p[1])&&onPanel(p))targets[h.id]=9;}else for(int i=0;i<buttons.length;i++){if(i==7&&page!=0)continue;if(buttons[i].contains(p[0],p[1])){targets[h.id]=i;hover=i;break;}}}}
        if(f.time==lastInteractionFrame)return;lastInteractionFrame=f.time;
        boolean both=byId[0]!=null&&byId[1]!=null&&byId[0].pinch&&byId[1].pinch&&planes[0]!=null&&planes[1]!=null;
        if(resizing&&!both){cancelWeb();resizing=false;dragId=-1;for(int i=0;i<2;i++)wasPinch[i]=byId[i]!=null&&byId[i].pinch;return;}
        if(both&&(resizing||dragId>=0||((!wasPinch[0]||!wasPinch[1])&&onPanel(hits[0])&&onPanel(hits[1])&&targets[0]<0&&targets[1]<0))){
            cancelWeb();
            float span=(float)Math.hypot(planes[0][0]-planes[1][0],planes[0][1]-planes[1][1]);
            if(!resizing&&span>.10f){resizing=true;dragId=-1;startSpan=span;startWidth=config.width;}
            if(resizing){config.width=Math3.clamp(startWidth*span/startSpan,.7f,3);lastPanel=0;}
        }else if(webHand>=0){int i=webHand;if(byId[i]==null){cancelWeb();}else if(!byId[i].pinch){browser.up();webHand=-1;}else if(hits[i]==null){cancelWeb();}else browser.move(hits[i][0],hits[i][1]);
        }else if(dragId>=0){int i=dragId;if(byId[i]==null||!byId[i].pinch||planes[i]==null){dragId=-1;}else{config.panelX=Math3.clamp(planes[i][0]+dragX,-config.distance*.8f,config.distance*.8f);config.panelY=Math3.clamp(planes[i][1]+dragY,-config.distance*.6f,config.distance*.6f);}}
        else {for(int i=0;i<2;i++){Tracking.Hand h=byId[i];if(h==null||!h.pinch||wasPinch[i])continue;if(targets[i]>=0){if(targets[i]==9&&page==3){browser.click(hits[i][0],hits[i][1]);lastPanel=0;}else action(targets[i],now);break;}float[] p=hits[i];if(page==3&&p!=null&&browser.content(p[0],p[1])){browser.down(p[0],p[1]);webHand=i;break;}if(p!=null&&dragBar.contains(p[0],p[1])&&planes[i]!=null){dragId=i;dragX=config.panelX-planes[i][0];dragY=config.panelY-planes[i][1];lastPanel=0;break;}}}
        for(int i=0;i<2;i++)wasPinch[i]=byId[i]!=null&&byId[i].pinch;
    }
    private void drawHands(Canvas c,Tracking.Frame f,long now){for(Tracking.Hand h:f.hands){float[][] projected=new float[21][];for(int i=0;i<21;i++)projected[i]=project(handPoint(h,i,f,now));paint.setColor(h.pinch?0xfff8cf77:0xff72e2c5);paint.setStrokeWidth(2.5f);if(config.showHands){for(int[] b:bones){float[] a=projected[b[0]],d=projected[b[1]];if(a!=null&&d!=null)c.drawLine(a[0],a[1],d[0],d[1],paint);}for(float[] p:projected)if(p!=null)c.drawCircle(p[0],p[1],3.2f,paint);}
        float[] hit=hit(h,f,now);if(hit!=null){float[] pos=panelPoint(hit[0]/960,hit[1]/540);float[] end=world(pos[0],pos[1],pos[2]),tip=projected[8];if(end!=null&&hit[0]>=0&&hit[0]<=960&&hit[1]>=0&&hit[1]<=540){if(tip!=null)c.drawLine(tip[0],tip[1],end[0],end[1],paint);paint.setStyle(Paint.Style.STROKE);c.drawCircle(end[0],end[1],7,paint);paint.setStyle(Paint.Style.FILL);}}}}
    @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_UP){long now=SystemClock.uptimeMillis();if(now-lastTap<400){lastTap=0;activity.settings();}else lastTap=now;performClick();return true;}return true;}
    @Override public boolean performClick(){super.performClick();return true;}
}
