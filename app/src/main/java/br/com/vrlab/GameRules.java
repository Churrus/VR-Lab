package br.com.vrlab;

/** Pure geometry shared by the game client and the privileged touch bridge. */
final class GameRules {
    static final int W=960,H=380,N=13;
    static final int DX=0,DY=1,LOOK=2,MX=3,MY=4,MOVE=5,AX=6,AY=7,ACTION=8,LX=9,LY=10,JX=11,JY=12;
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
    static float[] imageRect(float w,float h,boolean fill){float s=fill?Math.max(w/W,h/H):Math.min(w/W,h/H);float dw=W*s,dh=H*s;return new float[]{(w-dw)/2,(h-dh)/2,dw,dh};}
    // A visible 2D cursor maps the central 84% of the camera to the whole eye viewport.
    // Unlike physical rays, this makes every menu option reachable even with a narrow camera FOV.
    static float[] cursor(float x,float y,float offsetX,float offsetY,float w,float h){
        return new float[]{clamp((x+offsetX-.08f)/.84f,0,1)*w,clamp((y+offsetY-.08f)/.84f,0,1)*h};
    }
    static float[] menuImageRect(float w,float h){float[] r=imageRect(w*.96f,h*.62f,false);r[0]+=w*.02f;r[1]+=h*.36f;return r;}
    static float[] map(float x,float y,float[] r){return new float[]{(x-r[0])/r[2]*W,(y-r[1])/r[3]*H};}
    static boolean valid(float[] s){if(s==null||s.length!=N)return false;for(float v:s)if(!Float.isFinite(v))return false;
        return Math.abs(s[DX])<=55&&Math.abs(s[DY])<=45&&flag(s[LOOK])&&flag(s[MOVE])&&flag(s[ACTION])&&Math.abs(s[MX])<=1&&Math.abs(s[MY])<=1&&s[AX]>=0&&s[AX]<W&&s[AY]>=0&&s[AY]<H&&s[LX]>=.25f&&s[LX]<=.85f&&s[LY]>=.15f&&s[LY]<=.75f&&s[JX]>=.07f&&s[JX]<=.45f&&s[JY]>=.35f&&s[JY]<=.88f;}
    private static boolean flag(float x){return x==0||x==1;}
    static float[] idle(){float[] s=new float[N];s[LX]=.62f;s[LY]=.45f;s[JX]=.15f;s[JY]=.73f;return s;}
}
