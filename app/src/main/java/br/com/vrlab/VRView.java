package br.com.vrlab;

import android.graphics.*;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.util.Locale;

final class VRView extends View {
    private final MainActivity activity; private final Config config; private final Tracking tracking;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Bitmap panel=Bitmap.createBitmap(960,540,Bitmap.Config.ARGB_8888); private final Canvas panelCanvas=new Canvas(panel);
    private final float[] mesh=new float[(12+1)*(8+1)*2]; private final boolean[] wasPinch=new boolean[2];
    private final int[][] bones={{0,1},{1,2},{2,3},{3,4},{0,5},{5,6},{6,7},{7,8},{5,9},{9,10},{10,11},{11,12},{9,13},{13,14},{14,15},{15,16},{13,17},{17,18},{18,19},{19,20},{17,0}};
    private final RectF[] buttons={new RectF(40,320,310,410),new RectF(345,320,615,410),new RectF(650,320,920,410),new RectF(40,430,310,510),new RectF(345,430,615,510),new RectF(650,430,920,510)};
    private final String[] labels={"- DISTÂNCIA","+ DISTÂNCIA","TESTAR PINÇA","- TAMANHO","+ TAMANHO","RECENTRALIZAR"};
    private long lastDraw,lastPanel,lastTap,lastInteractionFrame; private float fps; private int clicks,hover=-1; private long flash;
    private float halfW,halfH,focal,eye,shift;private float[] view=Math3.identity();
    VRView(MainActivity a,Config c,Tracking t){super(a);activity=a;config=c;tracking=t;setFocusable(true);}
    void resetGestures(){wasPinch[0]=wasPinch[1]=true;lastInteractionFrame=tracking.latest.time;}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);long now=SystemClock.uptimeMillis();if(lastDraw>0){float instant=1000f/Math.max(1,now-lastDraw);fps=fps==0?instant:.94f*fps+.06f*instant;}lastDraw=now;
        view=activity.viewRotation();Tracking.Frame frame=tracking.latest;boolean fresh=now-frame.time<250;processGestures(frame,fresh,now);if(now-lastPanel>150){updatePanel(frame,fresh,now);lastPanel=now;}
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
    private void updatePanel(Tracking.Frame frame,boolean fresh,long now){Canvas c=panelCanvas;c.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR);paint.setColor(Color.rgb(26,39,58));c.drawRoundRect(0,0,960,540,32,32,paint);paint.setColor(Color.rgb(66,94,119));paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3);c.drawRoundRect(3,3,957,537,30,30,paint);paint.setStyle(Paint.Style.FILL);
        text(c,"VR LAB  /  01",40,70,48,Color.WHITE,true);text(c,"Laboratório de profundidade e mãos",40,115,32,0xffb2c7da,false);
        text(c,String.format(Locale.US,"PAINEL %.2f m    |    LARGURA %.2f m    |    FOV %.0f°",config.distance,config.width,config.fov),40,175,29,0xffe2ebf3,false);
        text(c,String.format(Locale.US,"TELA %.0f FPS   |   MÃOS %.0f Hz   |   PROCESS. %.0f ms",fps,fresh?frame.hz:0,fresh?frame.processingMs:0),40,225,28,0xff8ce5bd,false);
        text(c,tracking.status+"  •  mãos: "+(fresh?frame.hands.length:0)+"  •  pinças: "+clicks,40,265,27,Color.WHITE,false);
        text(c,activity.sensorReady?"Aponte e faça pinça • Duplo toque: ajustes":"Sensor de rotação não disponível",40,300,23,0xffa5b9ce,false);
        for(int i=0;i<buttons.length;i++){RectF r=buttons[i];paint.setColor(i==2&&now<flash?0xff247f64:i==hover?0xff39769a:0xff30475e);c.drawRoundRect(r,17,17,paint);paint.setTextSize(25);paint.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));float x=r.centerX()-paint.measureText(labels[i])/2;text(c,labels[i],x,r.centerY()+9,25,Color.WHITE,true);}
    }
    private void text(Canvas c,String s,float x,float y,float size,int color,boolean bold){paint.setColor(color);paint.setTextSize(size);paint.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));c.drawText(s,x,y,paint);}
    private void drawPanel(Canvas c){float width=config.width,height=width*540f/960f;int index=0;for(int j=0;j<=8;j++)for(int i=0;i<=12;i++){float x=(i/12f-.5f)*width,y=(.5f-j/8f)*height+.05f;float[] p=world(x,y,-config.distance);if(p==null)return;mesh[index++]=p[0];mesh[index++]=p[1];}paint.setColor(Color.WHITE);c.drawBitmapMesh(panel,12,8,mesh,0,null,0,paint);}
    private float[] ray(float x,float y,float aspect){float t=(float)Math.tan(Math.toRadians(config.cameraFov/2));return new float[]{(2*(x+config.cameraX)-1)*t,(1-2*(y+config.cameraY))*t/aspect,-1};}
    private float[] landmark(Tracking.Hand h,int i,Tracking.Frame frame,long now){float ms=Math.min(config.prediction,Math.max(0,now-frame.time+config.prediction*.5f));float[] p=h.points[i],v=h.velocity[i];return new float[]{p[0]+v[0]*ms,p[1]+v[1]*ms,p[2]+v[2]*ms};}
    // Monocular depth is approximate: infer wrist distance from apparent palm size.
    private float[] handPoint(Tracking.Hand h,int i,Tracking.Frame frame,long now){float[] p=landmark(h,i,frame,now),r=ray(p[0],p[1],frame.aspect);float[] a=h.points[0],b=h.points[9];float span=(float)Math.hypot(a[0]-b[0],(a[1]-b[1])/frame.aspect);float t=(float)Math.tan(Math.toRadians(config.cameraFov/2));float depth=Math3.clamp(.085f/Math.max(.03f,span*2*t),.25f,1.2f);float d=Math3.clamp(depth+(p[2]-a[2])*depth*1.2f,.18f,1.5f);return new float[]{r[0]*d,r[1]*d,-d};}
    private float[] hit(Tracking.Hand h,Tracking.Frame frame,long now){float[] p=landmark(h,8,frame,now),r=ray(p[0],p[1],frame.aspect);float[] dir=Math3.vec(Math3.transpose(view),r[0],r[1],r[2]);if(dir[2]>=-.03f)return null;float t=-config.distance/dir[2];float x=dir[0]*t,y=dir[1]*t;return new float[]{(x/config.width+.5f)*960,(.5f-(y-.05f)/(config.width*540f/960f))*540};}
    private void processGestures(Tracking.Frame f,boolean fresh,long now){hover=-1;if(!fresh){wasPinch[0]=wasPinch[1]=false;return;}boolean[] visible=new boolean[2];boolean newFrame=f.time!=lastInteractionFrame;for(Tracking.Hand h:f.hands){visible[h.id]=true;float[] p=hit(h,f,now);int target=-1;if(p!=null)for(int i=0;i<buttons.length;i++)if(buttons[i].contains(p[0],p[1])){target=i;break;}if(target>=0)hover=target;if(newFrame){if(h.pinch&&!wasPinch[h.id]&&target>=0){switch(target){case 0:config.distance=Math3.clamp(config.distance-.25f,1,10);break;case 1:config.distance=Math3.clamp(config.distance+.25f,1,10);break;case 2:clicks++;flash=now+350;break;case 3:config.width=Math3.clamp(config.width-.15f,.7f,3);break;case 4:config.width=Math3.clamp(config.width+.15f,.7f,3);break;case 5:activity.recenter();break;}lastPanel=0;}wasPinch[h.id]=h.pinch;}}if(newFrame){for(int i=0;i<2;i++)if(!visible[i])wasPinch[i]=false;lastInteractionFrame=f.time;}}
    private void drawHands(Canvas c,Tracking.Frame f,long now){for(Tracking.Hand h:f.hands){float[][] projected=new float[21][];for(int i=0;i<21;i++)projected[i]=project(handPoint(h,i,f,now));paint.setColor(h.pinch?0xfff8cf77:0xff72e2c5);paint.setStrokeWidth(2.5f);for(int[] b:bones){float[] a=projected[b[0]],d=projected[b[1]];if(a!=null&&d!=null)c.drawLine(a[0],a[1],d[0],d[1],paint);}for(float[] p:projected)if(p!=null)c.drawCircle(p[0],p[1],3.2f,paint);
        float[] hit=hit(h,f,now);if(hit!=null){float x=(hit[0]/960-.5f)*config.width,y=(.5f-hit[1]/540)*(config.width*540f/960)+.05f;float[] end=world(x,y,-config.distance),tip=projected[8];if(end!=null&&hit[0]>=0&&hit[0]<=960&&hit[1]>=0&&hit[1]<=540){if(tip!=null)c.drawLine(tip[0],tip[1],end[0],end[1],paint);paint.setStyle(Paint.Style.STROKE);c.drawCircle(end[0],end[1],7,paint);paint.setStyle(Paint.Style.FILL);}}}}
    @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_UP){long now=SystemClock.uptimeMillis();if(now-lastTap<400){lastTap=0;activity.settings();}else lastTap=now;performClick();return true;}return true;}
    @Override public boolean performClick(){super.performClick();return true;}
}
