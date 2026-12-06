package br.com.vrlab;
public final class GameRulesTest {
    private static int checks;
    static void check(boolean pass){checks++;if(!pass)throw new AssertionError("case "+checks);}
    static void near(float a,float b){check(Math.abs(a-b)<.002f);}
    static float[] view(float yaw,float pitch){double a=Math.toRadians(yaw),b=Math.toRadians(pitch);float[] y={(float)Math.cos(a),0,(float)-Math.sin(a),0,1,0,(float)Math.sin(a),0,(float)Math.cos(a)};float[] x={1,0,0,0,(float)Math.cos(b),(float)-Math.sin(b),0,(float)Math.sin(b),(float)Math.cos(b)};return Math3.transpose(Math3.mul(y,x));}
    public static void main(String[] args){
        for(int yaw=-175;yaw<=175;yaw+=5)for(int pitch=-80;pitch<=80;pitch+=5){float[] a=GameRules.angles(view(yaw,pitch));near(a[0],yaw);near(a[1],pitch);}
        near(GameRules.wrap(-358),2);near(GameRules.wrap(358),-2);
        float[] d=GameRules.delta(new float[]{179,0},new float[]{-179,5},5,5,false);near(d[0],10);near(d[1],-25);
        d=GameRules.delta(new float[]{0,0},new float[]{0,5},5,5,true);near(d[1],25);
        d=GameRules.delta(new float[]{0,0},new float[]{90,10},5,5,false);near(d[0],0);near(d[1],0);
        for(int w=300;w<=1400;w+=50)for(int h=400;h<=1200;h+=50)for(boolean fill:new boolean[]{false,true}){float[] r=GameRules.imageRect(w,h,fill);near(r[2]/r[3],960f/380);for(int x=0;x<=960;x+=120)for(int y=0;y<=380;y+=95){float[] xy=GameRules.map(r[0]+r[2]*x/960f,r[1]+r[3]*y/380f,r);near(xy[0],x);near(xy[1],y);}}
        float[] s=GameRules.idle();check(GameRules.valid(s));for(int i=0;i<s.length;i++){float[] invalid=s.clone();invalid[i]=Float.NaN;check(!GameRules.valid(invalid));invalid[i]=Float.POSITIVE_INFINITY;check(!GameRules.valid(invalid));}check(!GameRules.valid(new float[1]));check(!GameRules.valid(null));
        s[GameRules.DX]=56;check(!GameRules.valid(s));s=GameRules.idle();s[GameRules.ACTION]=1;s[GameRules.AX]=960;check(!GameRules.valid(s));s[GameRules.AX]=959;check(GameRules.valid(s));
        // All 12 menu centers and the top button can be reached from the central camera region.
        for(int w=300;w<=1600;w+=100)for(int h=400;h<=1200;h+=100){
            float[] rect=GameRules.menuImageRect(w,h);
            check(rect[0]>=0&&rect[1]>=h*.36f-.001f&&rect[0]+rect[2]<=w+.001f&&rect[1]+rect[3]<=h+.001f);
            near(rect[2]/rect[3],960f/380);
            for(int i=0;i<13;i++){
                float x=i==12?.5f:.185f+(i%3)*.31f,y=i==12?.22f:.4695f+(i/3)*.087f;
                float[] p=GameRules.cursor(.08f+.84f*x,.08f+.84f*y,0,0,w,h);near(p[0]/w,x);near(p[1]/h,y);
            }
            for(int x=0;x<=960;x+=120)for(int y=0;y<=380;y+=95){
                float sx=rect[0]+rect[2]*x/960f,sy=rect[1]+rect[3]*y/380f;
                float[] cur=GameRules.cursor(.08f+.84f*sx/w,.08f+.84f*sy/h,0,0,w,h);
                float[] p=GameRules.map(cur[0],cur[1],rect);near(p[0],x);near(p[1],y);
            }
            float[] lo=GameRules.cursor(-1,-1,0,0,w,h),hi=GameRules.cursor(2,2,0,0,w,h);near(lo[0],0);near(lo[1],0);near(hi[0],w);near(hi[1],h);
        }
        System.out.println("GameRules OK: "+checks+" verificações");
    }
}
