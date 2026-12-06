package br.com.vrlab;

/** Pure geometry shared by the game client and the privileged touch bridge. */
final class GameRules {
    static final int W=960,H=380,N=15;
    static final int DX=0,DY=1,LOOK=2,MX=3,MY=4,MOVE=5,AX=6,AY=7,ACTION=8,LX=9,LY=10,JX=11,JY=12,MOUSE=13,ACTION_KIND=14;
    static float clamp(float x,float min,float max){return Math.max(min,Math.min(max,x));}
    // A view matrix maps world -> head. Its transpose maps the forward ray to world.
    static float[] angles(float[] view){float x=-view[6],y=-view[7],z=-view[8];return new float[]{(float)Math.toDegrees(Math.atan2(x,-z)),(float)Math.toDegrees(Math.atan2(y,Math.hypot(x,z)))};}
    static float wrap(float degrees){return (degrees+540f)%360f-180f;}
    static float[] delta(float[] old,float[] next,float sx,float sy,boolean invert){
        float yaw=wrap(next[0]-old[0]),pitch=next[1]-old[1];
        if(Math.abs(yaw)>45||Math.abs(pitch)>45)return new float[]{0,0};
        // Default FPS touch mapping; both axes can be inverted in each game profile.
        return new float[]{clamp(yaw*sx,-55,55),clamp(-pitch*sy*(invert?-1:1),-45,45)};
    }
    static float[] imageRect(float w,float h,boolean fill){return imageRect(w,h,fill,1f);}
    static float[] imageRect(float w,float h,boolean fill,float zoom){float s=(fill?Math.max(w/W,h/H):Math.min(w/W,h/H))*clamp(zoom,.5f,1.5f);float dw=W*s,dh=H*s;return new float[]{(w-dw)/2,(h-dh)/2,dw,dh};}
    // A visible 2D cursor maps the central 84% of the camera to the whole eye viewport.
    // Unlike physical rays, this makes every menu option reachable even with a narrow camera FOV.
    static float[] cursor(float x,float y,float offsetX,float offsetY,float w,float h){
        return new float[]{clamp((x+offsetX-.08f)/.84f,0,1)*w,clamp((y+offsetY-.08f)/.84f,0,1)*h};
    }
    static float[] menuImageRect(float w,float h){float[] r=imageRect(w*.96f,h*.62f,false);r[0]+=w*.02f;r[1]+=h*.36f;return r;}
    static float[] map(float x,float y,float[] r){return new float[]{(x-r[0])/r[2]*W,(y-r[1])/r[3]*H};}
    // One intentional click may wait briefly for the current input frame. No stale clicks.
    static final class DirectTap {
        private float[] point; private long expires; private boolean inFlight;
        boolean offer(float x,float y,float[] rect,long now){
            if(point!=null||inFlight)return false;
            float[] p=map(x,y,rect);
            if(!Float.isFinite(p[0])||!Float.isFinite(p[1])||p[0]<0||p[0]>=W||p[1]<0||p[1]>=H)return false;
            point=p;expires=now+500;return true;
        }
        float[] pending(long now){if(point!=null&&now>expires)point=null;return point;}
        void sent(){point=null;inFlight=true;}
        boolean waiting(boolean busy){if(inFlight&&!busy)inFlight=false;return inFlight;}
        void reset(){point=null;inFlight=false;}
    }
    // Accumulate sub-threshold rotation against a reference; no absolute heading jump on resume.
    static final class HeadFilter {
        private float[] ref; private float fx,fy;
        void reset(){ref=null;fx=fy=0;}
        float[] step(float[] angles,float sx,float sy,boolean ix,boolean iy,float dead,float smoothing){
            if(ref==null){ref=angles.clone();return new float[2];}
            float yaw=wrap(angles[0]-ref[0]),pitch=angles[1]-ref[1];
            if(Math.abs(yaw)>45||Math.abs(pitch)>45){reset();ref=angles.clone();return new float[2];}
            if(Math.hypot(yaw,pitch)>=dead){ref=angles.clone();fx+=yaw*sx*(ix?-1:1);fy+=-pitch*sy*(iy?-1:1);}
            float gain=1-clamp(smoothing,0,.8f);
            float x=clamp(fx*gain,-55,55),y=clamp(fy*gain,-45,45);
            if(Math.abs(fx)<.025f)x=fx;if(Math.abs(fy)<.025f)y=fy;
            fx-=x;fy-=y;return new float[]{x,y};
        }
    }
    // UI transitions are deliberate, and transport errors never change the menu state.
    static final class MenuGuard {
        private long switchedAt=-1000, holdStart=-1;
        private boolean needsRelease=true;
        void transition(long now){switchedAt=now;holdStart=-1;needsRelease=true;}
        boolean ready(long now){return now-switchedAt>=500;}
        boolean twoHandOpen(boolean playing,boolean fresh,boolean bothUpper,boolean observedRelease,long now){
            if(!fresh){holdStart=-1;return false;}
            if(observedRelease){needsRelease=false;holdStart=-1;}
            if(!playing||!bothUpper||needsRelease||!ready(now)){holdStart=-1;return false;}
            if(holdStart<0)holdStart=now;
            if(now-holdStart<800)return false;
            transition(now);return true;
        }
    }
    static final class InputFault {
        private String reason="";
        boolean blocked(){return !reason.isEmpty();}
        String reason(){return reason;}
        void reset(){reason="";}
        boolean observe(String status){
            if(blocked()||status==null||status.isEmpty()||"OK".equals(status)||"Aguardando comandos".equals(status))return false;
            reason=status;return true;
        }
    }
    // No mouse button or key may be generated by a head delta alone.
    static int mouseButtons(float[] s){return s[ACTION]==1?(s[ACTION_KIND]==1?1:s[ACTION_KIND]==2?2:0):0;}
    static int mouseKeys(float[] s){int k=0;if(s[MOVE]==1){if(s[MY]<-.25f)k|=1;if(s[MX]<-.25f)k|=2;if(s[MY]>.25f)k|=4;if(s[MX]>.25f)k|=8;}if(s[ACTION]==1&&s[ACTION_KIND]==3)k|=16;return k;}
    static boolean valid(float[] s){if(s==null||s.length!=N)return false;for(float v:s)if(!Float.isFinite(v))return false;
        return Math.abs(s[DX])<=55&&Math.abs(s[DY])<=45&&flag(s[LOOK])&&flag(s[MOVE])&&flag(s[ACTION])&&flag(s[MOUSE])&&s[ACTION_KIND]>=0&&s[ACTION_KIND]<=3&&s[ACTION_KIND]==(int)s[ACTION_KIND]&&Math.abs(s[MX])<=1&&Math.abs(s[MY])<=1&&s[AX]>=0&&s[AX]<W&&s[AY]>=0&&s[AY]<H&&s[LX]>=.25f&&s[LX]<=.85f&&s[LY]>=.15f&&s[LY]<=.75f&&s[JX]>=.07f&&s[JX]<=.45f&&s[JY]>=.35f&&s[JY]<=.88f;}
    private static boolean flag(float x){return x==0||x==1;}
    static float[] idle(){float[] s=new float[N];s[LX]=.62f;s[LY]=.45f;s[JX]=.15f;s[JY]=.73f;return s;}
}
