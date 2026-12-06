package br.com.vrlab;

import android.content.SharedPreferences;
import android.graphics.*;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.InputDevice;
import java.util.Locale;

/** Opt-in immersive 2D game projection. Controls are scoped to the current virtual display. */
final class GamingMode {
    private final MainActivity activity;private final AndroidPanel apps;private final Config config;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final boolean[] pinched={true,true};private final float[][] pointer=new float[2][];
    private boolean active,menu=true,freeTouch,fill=false,invertX,invertY,blocked,mouse=true,gestures=true;private float zoom=1f,dead=.35f,smoothing=.20f;private int menuPage,actionKind;private final GameRules.HeadFilter head=new GameRules.HeadFilter();private final GameRules.DirectTap directTap=new GameRules.DirectTap();private float sensitivityX=5,sensitivityY=5,lookX=.62f,lookY=.45f,joyX=.15f,joyY=.73f;
    private float attackX=.88f,attackY=.62f,useX=.78f,useY=.78f,jumpX=.91f,jumpY=.85f;
    private int moveHand=-1,actionHand=-1;private float moveStartX,moveStartY,actionX,actionY;private float joyAxisX,joyAxisY;private int padAction;
    private float pendingX,pendingY;private long lastSent,lastFrame,bothSince;private final GameRules.MenuGuard menuGuard=new GameRules.MenuGuard();private final GameRules.InputFault inputFault=new GameRules.InputFault();private String pkg="",message="";
    private static final String[] OPTIONS={"JOGAR / PAUSAR","VOLTAR À JANELA","PREENCHER / AJUSTAR","SENS. X −","SENS. X +","INVERTER X","SENS. Y −","SENS. Y +","INVERTER Y","RECENTRALIZAR","MAIS AJUSTES","TOQUE LIVRE"};
    private static final String[] EXTRA={"MOUSE / TOQUE","ZOOM −","ZOOM +","ZONA −","ZONA +","GESTOS","SUAV. −","SUAV. +","CALIBRAR PERFIL","RECENTRALIZAR","VOLTAR","TOQUE LIVRE"};
    private long lastUiClick;private float[] flashPoint;private long flashUntil;
    private int calibration; // 1 camera anchor, 2 joystick, 3 attack, 4 use, 5 jump
    GamingMode(MainActivity a,AndroidPanel p,Config c){activity=a;apps=p;config=c;}
    boolean active(){return active;}
    boolean start(){if(!apps.startGame())return false;pkg=apps.gamePackage();load();active=true;menu=true;menuPage=0;freeTouch=false;calibration=0;message="TOQUE LIVRE: menus. JOGAR: cabeça. MAIS AJUSTES: zoom e mouse.";blocked=false;lastUiClick=0;flashPoint=null;inputFault.reset();menuGuard.transition(SystemClock.uptimeMillis());reset();return true;}
    void stop(){if(!active)return;save();active=false;reset();apps.stopGame();}
    private SharedPreferences prefs(){return activity.getSharedPreferences("game_profiles",0);}
    private void load(){SharedPreferences p=prefs();sensitivityX=p.getFloat(pkg+".sx",5);sensitivityY=p.getFloat(pkg+".sy",5);invertX=p.getBoolean(pkg+".ix",false);invertY=p.getBoolean(pkg+".iy",false);fill=p.getBoolean(pkg+".fit082",false);mouse=p.getBoolean(pkg+".mouse",true);gestures=p.getBoolean(pkg+".gestures",true);zoom=GameRules.clamp(p.getFloat(pkg+".zoom",1f),.5f,1.5f);dead=GameRules.clamp(p.getFloat(pkg+".dead",.35f),0,2);smoothing=GameRules.clamp(p.getFloat(pkg+".smooth",.20f),0,.8f);lookX=p.getFloat(pkg+".lx",.62f);lookY=p.getFloat(pkg+".ly",.45f);joyX=p.getFloat(pkg+".jx",.15f);joyY=p.getFloat(pkg+".jy",.73f);attackX=p.getFloat(pkg+".ax",.88f);attackY=p.getFloat(pkg+".ay",.62f);useX=p.getFloat(pkg+".ux",.78f);useY=p.getFloat(pkg+".uy",.78f);jumpX=p.getFloat(pkg+".px",.91f);jumpY=p.getFloat(pkg+".py",.85f);}
    private void save(){if(pkg.isEmpty())return;prefs().edit().putFloat(pkg+".sx",sensitivityX).putFloat(pkg+".sy",sensitivityY).putBoolean(pkg+".ix",invertX).putBoolean(pkg+".iy",invertY).putBoolean(pkg+".fit082",fill).putBoolean(pkg+".mouse",mouse).putBoolean(pkg+".gestures",gestures).putFloat(pkg+".zoom",zoom).putFloat(pkg+".dead",dead).putFloat(pkg+".smooth",smoothing).putFloat(pkg+".lx",lookX).putFloat(pkg+".ly",lookY).putFloat(pkg+".jx",joyX).putFloat(pkg+".jy",joyY).putFloat(pkg+".ax",attackX).putFloat(pkg+".ay",attackY).putFloat(pkg+".ux",useX).putFloat(pkg+".uy",useY).putFloat(pkg+".px",jumpX).putFloat(pkg+".py",jumpY).apply();}
    private void reset(){directTap.reset();pinched[0]=pinched[1]=true;moveHand=actionHand=-1;joyAxisX=joyAxisY=0;padAction=0;actionKind=0;head.reset();pendingX=pendingY=0;lastFrame=0;lastSent=0;bothSince=0;}
    private void toggleMenu(){menu=!menu;menuPage=0;freeTouch=false;calibration=0;apps.pauseGameInput();reset();inputFault.reset();menuGuard.transition(SystemClock.uptimeMillis());save();}
    boolean back(){if(!active)return false;if(!menu){toggleMenu();return true;}if(freeTouch||calibration!=0){freeTouch=false;calibration=0;reset();return true;}if(menuPage!=0){menuPage=0;return true;}stop();return true;}
    private float[] bounds(float w,float h){return menu&&(freeTouch||calibration!=0)?GameRules.menuImageRect(w,h):GameRules.imageRect(w,h,!menu&&fill,menu?1f:zoom);}
    private float[] handPoint(Tracking.Hand hand,Tracking.Frame frame,float w,float h){return GameRules.cursor(hand.points[8][0],hand.points[8][1],config.cameraX,config.cameraY,w,h);}
    private RectF menuButton(int i,float w,float h){float bw=w*.30f,bh=h*.079f,x=w*.035f+(i%3)*w*.31f,y=h*.43f+(i/3)*h*.087f;return new RectF(x,y,x+bw,y+bh);}
    private RectF gameButton(int i,float w,float h){return new RectF(w*.71f,h*(.45f+i*.105f),w*.94f,h*(.54f+i*.105f));}
    private RectF moveButton(float w,float h){return new RectF(w*.06f,h*.56f,w*.30f,h*.77f);}
    private RectF topButton(float w,float h){return new RectF(w*.30f,h*.18f,w*.70f,h*.26f);}
    private int menuHit(float x,float y,float w,float h){if(topButton(w,h).contains(x,y))return 20;for(int i=0;i<OPTIONS.length;i++)if(menuButton(i,w,h).contains(x,y))return i;return -1;}
    private void select(int i){if(i==20){message="Orientação ativa";toggleMenu();return;}if(menuPage==1){switch(i){case 0:mouse=!mouse;apps.pauseGameInput();reset();message=mouse?"Mouse relativo: sem toque de câmera":"Toque: use área livre, pode gerar ações";break;case 1:zoom=Math.max(.5f,zoom-.1f);break;case 2:zoom=Math.min(1.5f,zoom+.1f);break;case 3:dead=Math.max(0,dead-.1f);break;case 4:dead=Math.min(2,dead+.1f);break;case 5:gestures=!gestures;break;case 6:smoothing=Math.max(0,smoothing-.1f);break;case 7:smoothing=Math.min(.8f,smoothing+.1f);break;case 8:calibration=1;message="Aponte para a área livre da câmera do jogo";break;case 9:head.reset();pendingX=pendingY=0;message="Orientação redefinida";break;case 10:menuPage=0;break;case 11:freeTouch=true;message="Toque livre: aponte e faça pinça na imagem";break;}save();return;}switch(i){case 0:message="Orientação ativa";toggleMenu();return;case 1:stop();return;case 2:fill=!fill;break;case 3:sensitivityX=Math.max(1,sensitivityX-1);break;case 4:sensitivityX=Math.min(15,sensitivityX+1);break;case 5:invertX=!invertX;break;case 6:sensitivityY=Math.max(1,sensitivityY-1);break;case 7:sensitivityY=Math.min(15,sensitivityY+1);break;case 8:invertY=!invertY;break;case 9:head.reset();pendingX=pendingY=0;message="Orientação redefinida";break;case 10:menuPage=1;message="Mouse, zoom, zona morta e suavização";break;case 11:freeTouch=true;message="Toque livre: aponte e faça pinça na imagem";break;}save();}
    private void calibrate(float x,float y){float nx=x/GameRules.W,ny=y/GameRules.H;switch(calibration){case 1:lookX=GameRules.clamp(nx,.25f,.85f);lookY=GameRules.clamp(ny,.15f,.75f);message="Agora aponte para o centro do joystick";break;case 2:joyX=GameRules.clamp(nx,.07f,.45f);joyY=GameRules.clamp(ny,.35f,.88f);message="Agora aponte para o botão de atacar";break;case 3:attackX=nx;attackY=ny;message="Agora aponte para o botão de interagir";break;case 4:useX=nx;useY=ny;message="Agora aponte para o botão de pular";break;case 5:jumpX=nx;jumpY=ny;message="Perfil salvo para este aplicativo";save();calibration=0;return;}calibration++;}
    private boolean inside(float[] p){return p[0]>=0&&p[0]<GameRules.W&&p[1]>=0&&p[1]<GameRules.H;}
    private void feedback(float x,float y,long now){flashPoint=new float[]{x,y};flashUntil=now+230;}
    private boolean menuClick(float x,float y,float w,float h,long now){
        if(!menu||!menuGuard.ready(now)||now-lastUiClick<180)return false;
        if(freeTouch||calibration!=0){
            if(topButton(w,h).contains(x,y)){freeTouch=false;calibration=0;message="Controles do VR";lastUiClick=now;feedback(x,y,now);return true;}
            float[] p=GameRules.map(x,y,bounds(w,h));if(!inside(p))return false;
            if(calibration!=0)calibrate(p[0],p[1]);
            else if(apps.gameTap(p[0],p[1]))message="Toque enviado";else {message="Comando ocupado. Tente novamente.";return false;}
        }else{int hit=menuHit(x,y,w,h);if(hit<0)return false;select(hit);}
        lastUiClick=now;feedback(x,y,now);return true;
    }
    // Direct screen taps are a fallback for configuring the game outside the headset.
    boolean touch(float x,float y,float w,float h,long now){if(!active||blocked||!activity.gestureHostReady())return false;
        if(menu)return menuClick(x,y,w,h,now);if(topButton(w,h).contains(x,y)){if(menuGuard.ready(now)){toggleMenu();return true;}return false;}
        return !inputFault.blocked()&&menuGuard.ready(now)&&directTap.offer(x,y,bounds(w,h),now);}
    void update(Tracking.Frame f,boolean fresh,boolean allow,float[] view,float w,float h,long now){
        if(!active)return;if(!apps.active()){stop();return;}if(!allow){if(!blocked){reset();apps.pauseGameInput();blocked=true;}return;}if(blocked){reset();blocked=false;}
        boolean[] present={false,false},down={false,false};
        if(fresh)for(Tracking.Hand hand:f.hands){present[hand.id]=true;down[hand.id]=hand.pinch;pointer[hand.id]=handPoint(hand,f,w,h);}
        for(int i=0;i<2;i++)if(!present[i])pointer[i]=null;
        boolean bothUpper=down[0]&&down[1]&&pointer[0][1]<h*.43f&&pointer[1][1]<h*.43f;
        boolean observedRelease=(present[0]&&!down[0])||(present[1]&&!down[1]);
        bothSince=bothUpper?Math.max(1,now):0;
        if(menuGuard.twoHandOpen(!menu,fresh,bothUpper,observedRelease,now)){toggleMenu();return;}
        if(f.time!=lastFrame||!fresh){lastFrame=f.time;for(int i=0;i<2;i++){
            if(!down[i]||!present[i]){if(moveHand==i)moveHand=-1;if(actionHand==i)actionHand=-1;continue;}
            if(pinched[i]||bothSince!=0)continue;float x=pointer[i][0],y=pointer[i][1];
            if(menu){if(menuClick(x,y,w,h,now)){if(!menu)return;break;}continue;}
            if(topButton(w,h).contains(x,y)){if(menuGuard.ready(now)){toggleMenu();return;}continue;}
            if(inputFault.blocked()||!menuGuard.ready(now))continue;
            // VR action overlays take precedence. Other deliberate pinches click the game image,
            // including when the optional movement/action overlays are disabled.
            if(gestures){int button=-1;for(int k=0;k<3;k++)if(gameButton(k,w,h).contains(x,y)){button=k;break;}
                if(button>=0){if(actionHand<0){actionHand=i;actionKind=button+1;actionX=Math.min(959,GameRules.W*(button==0?attackX:button==1?useX:jumpX));actionY=Math.min(379,GameRules.H*(button==0?attackY:button==1?useY:jumpY));}continue;}
                if(moveButton(w,h).contains(x,y)){if(moveHand<0){moveHand=i;moveStartX=x;moveStartY=y;}continue;}}
            if(directTap.offer(x,y,bounds(w,h),now))break;
        }for(int i=0;i<2;i++)pinched[i]=!present[i]||down[i];}
        // Local menu clicks never depend on the game input worker. In free-touch mode
        // send single shell taps (the proven window-mode path), not transient pointer frames.
        if(!active||menu)return;
        // An unsupported relative mouse must not bounce the player back into the menu.
        // Stop issuing commands, release held inputs, and wait for a deliberate retry.
        if(inputFault.observe(apps.gameStatus())){apps.pauseGameInput();reset();}
        if(inputFault.blocked())return;
        // Prioritize explicit clicks over continuous camera frames. The serial worker cancels
        // held game pointers before injecting a single tap. Rebase the head while waiting.
        if(directTap.waiting(apps.gameInputBusy())){head.reset();pendingX=pendingY=0;return;}
        float[] tap=directTap.pending(now);
        if(tap!=null){head.reset();pendingX=pendingY=0;
            if(apps.gameTap(tap[0],tap[1])){directTap.sent();float[] r=bounds(w,h);feedback(r[0]+tap[0]*r[2]/GameRules.W,r[1]+tap[1]*r[3]/GameRules.H,now);}
            return;}
        if(bothSince==0){float[] d=head.step(GameRules.angles(view),sensitivityX,sensitivityY,invertX,invertY,dead,smoothing);pendingX=GameRules.clamp(pendingX+d[0],-2700,2700);pendingY=GameRules.clamp(pendingY+d[1],-1350,1350);}else head.reset();
        if(menu||bothSince!=0){pendingX=pendingY=0;}if(now-lastSent<33)return;
        float[] state=GameRules.idle();state[GameRules.MOUSE]=mouse?1:0;state[GameRules.LX]=lookX;state[GameRules.LY]=lookY;state[GameRules.JX]=joyX;state[GameRules.JY]=joyY;
        state[GameRules.LOOK]=!menu&&bothSince==0?1:0;state[GameRules.DX]=state[GameRules.LOOK]>0?GameRules.clamp(pendingX,-55,55):0;state[GameRules.DY]=state[GameRules.LOOK]>0?GameRules.clamp(pendingY,-45,45):0;
        float mx=joyAxisX,my=joyAxisY;if(moveHand>=0&&pointer[moveHand]!=null){mx=GameRules.clamp((pointer[moveHand][0]-moveStartX)/(w*.09f),-1,1);my=GameRules.clamp((pointer[moveHand][1]-moveStartY)/(h*.10f),-1,1);}
        if(!menu&&bothSince==0&&(Math.hypot(mx,my)>.12)){state[GameRules.MOVE]=1;state[GameRules.MX]=mx;state[GameRules.MY]=my;}
        if(bothSince==0&&actionHand>=0&&calibration==0){state[GameRules.ACTION_KIND]=actionKind;state[GameRules.ACTION]=1;state[GameRules.AX]=actionX;state[GameRules.AY]=actionY;}else if(!menu&&bothSince==0&&padAction!=0){state[GameRules.ACTION_KIND]=padAction==1?3:padAction==2?1:2;state[GameRules.ACTION]=1;state[GameRules.AX]=Math.min(959,GameRules.W*(padAction==1?jumpX:padAction==2?attackX:useX));state[GameRules.AY]=Math.min(379,GameRules.H*(padAction==1?jumpY:padAction==2?attackY:useY));}
        if(apps.gameFrame(state)){lastSent=now;pendingX-=state[GameRules.DX];pendingY-=state[GameRules.DY];}

    }
    private void label(Canvas c,String s,float x,float y,float size,int color){paint.setColor(color);paint.setTextSize(size);paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));c.drawText(s,x,y,paint);}
    private void centered(Canvas c,String s,RectF r,float size){paint.setTextSize(size);while(paint.measureText(s)>r.width()-6&&size>7)paint.setTextSize(--size);label(c,s,r.centerX()-paint.measureText(s)/2,r.centerY()+size*.34f,size,Color.WHITE);}
    private void button(Canvas c,RectF r,String s,float size){paint.setColor(0xe52a455a);c.drawRoundRect(r,8,8,paint);centered(c,s,r,size);}
    void draw(Canvas c,float w,float h){c.drawColor(Color.BLACK);float[] r=bounds(w,h);if(!apps.drawGame(c,new RectF(r[0],r[1],r[0]+r[2],r[1]+r[3])))label(c,"Aguardando imagem do jogo",12,h*.4f,h*.035f,Color.WHITE);
        if(menu){if(!freeTouch&&calibration==0){paint.setColor(0xc412202d);c.drawRect(0,h*.41f,w,h*.79f,paint);for(int i=0;i<OPTIONS.length;i++){String s=menuPage==0?OPTIONS[i]:EXTRA[i];if(menuPage==1){switch(i){case 0:s=mouse?"MOUSE REL.":"TOQUE";break;case 1:s="ZOOM − "+Math.round(zoom*100)+"%";break;case 3:s=String.format(Locale.US,"ZONA − %.1f°",dead);break;case 5:s=gestures?"BOTÕES ON":"BOTÕES OFF";break;case 6:s="SUAV. − "+Math.round(smoothing*100)+"%";break;}}else{if(i==3)s="X − ("+(int)sensitivityX+")";if(i==6)s="Y − ("+(int)sensitivityY+")";if(i==5)s="INV. X "+(invertX?"ON":"OFF");if(i==8)s="INV. Y "+(invertY?"ON":"OFF");if(i==2)s=fill?"PREENCHER":"AJUSTAR";}button(c,menuButton(i,w,h),s,h*.032f);}}else if(calibration!=0){label(c,"CALIBRAÇÃO "+calibration+"/5",8,h*.16f,h*.032f,Color.WHITE);}
            button(c,topButton(w,h),freeTouch||calibration!=0?"CONTROLES":"JOGAR",h*.036f);label(c,"VR GAMING • "+apps.gameStatus(),8,h*.12f,h*.026f,Color.WHITE);paint.setTextSize(h*.024f);String msg=message;int len=paint.breakText(msg,true,w-16,null);if(len>0){label(c,msg.substring(0,len),8,h*.30f,h*.024f,Color.WHITE);if(len<msg.length())label(c,msg.substring(len),8,h*.33f,h*.024f,Color.WHITE);}}
        else{button(c,topButton(w,h),"VR • MENU",h*.026f);if(inputFault.blocked()){
            paint.setColor(0xe52a2830);c.drawRoundRect(w*.05f,h*.29f,w*.95f,h*.43f,8,8,paint);
            centered(c,"CONTROLE PAUSADO",new RectF(w*.05f,h*.29f,w*.95f,h*.33f),h*.029f);
            centered(c,inputFault.reason(),new RectF(w*.05f,h*.33f,w*.95f,h*.38f),h*.025f);
            centered(c,mouse?"MENU > MAIS AJUSTES > TOQUE":"MENU > JOGAR para tentar novamente",new RectF(w*.05f,h*.38f,w*.95f,h*.43f),h*.023f);
        }if(gestures&&!inputFault.blocked()){button(c,moveButton(w,h),"ANDAR",h*.027f);String[] names={"ATACAR","USAR","PULAR"};for(int i=0;i<3;i++)button(c,gameButton(i,w,h),names[i],h*.027f);}}
        if(flashPoint!=null&&SystemClock.uptimeMillis()<flashUntil){paint.setColor(0xff72e2c5);c.drawCircle(flashPoint[0],flashPoint[1],h*.023f,paint);}
        for(int i=0;i<2;i++)if(pointer[i]!=null){paint.setColor(pinched[i]?0xffffd479:0xff72e2c5);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2);c.drawCircle(pointer[i][0],pointer[i][1],h*.018f,paint);paint.setStyle(Paint.Style.FILL);}
    }
    boolean key(KeyEvent e){if(!active||e.getKeyCode()==KeyEvent.KEYCODE_BACK)return false;int key=e.getKeyCode();boolean pressed=e.getAction()==KeyEvent.ACTION_DOWN;
        switch(key){case KeyEvent.KEYCODE_BUTTON_START:case KeyEvent.KEYCODE_ESCAPE:if(pressed&&e.getRepeatCount()==0&&menuGuard.ready(SystemClock.uptimeMillis()))toggleMenu();return true;case KeyEvent.KEYCODE_DPAD_LEFT:case KeyEvent.KEYCODE_A:joyAxisX=pressed?-1:0;return true;case KeyEvent.KEYCODE_DPAD_RIGHT:case KeyEvent.KEYCODE_D:joyAxisX=pressed?1:0;return true;case KeyEvent.KEYCODE_DPAD_UP:case KeyEvent.KEYCODE_W:joyAxisY=pressed?-1:0;return true;case KeyEvent.KEYCODE_DPAD_DOWN:case KeyEvent.KEYCODE_S:joyAxisY=pressed?1:0;return true;case KeyEvent.KEYCODE_BUTTON_A:case KeyEvent.KEYCODE_SPACE:padAction=pressed?1:0;return true;case KeyEvent.KEYCODE_BUTTON_R1:case KeyEvent.KEYCODE_BUTTON_R2:padAction=pressed?2:0;return true;case KeyEvent.KEYCODE_BUTTON_L1:case KeyEvent.KEYCODE_BUTTON_L2:padAction=pressed?3:0;return true;}return false;}
    boolean motion(MotionEvent e){if(!active||!e.isFromSource(InputDevice.SOURCE_JOYSTICK)||e.getAction()!=MotionEvent.ACTION_MOVE)return false;joyAxisX=GameRules.clamp(e.getAxisValue(MotionEvent.AXIS_X),-1,1);joyAxisY=GameRules.clamp(e.getAxisValue(MotionEvent.AXIS_Y),-1,1);return true;}
}
