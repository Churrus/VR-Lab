package br.com.vrlab;
public final class HeadControlTest {
    static int count;
    static void check(boolean b){count++;if(!b)throw new AssertionError("Case "+count);}
    static void near(float a,float b,float tolerance){check(Math.abs(a-b)<tolerance);}
    public static void main(String[] args){
        for(boolean ix:new boolean[]{false,true})for(boolean iy:new boolean[]{false,true})for(float smooth:new float[]{0,.2f,.8f}){
            GameRules.HeadFilter f=new GameRules.HeadFilter();float x=0,y=0;
            for(int i=0;i<=180;i++){float[] d=f.step(new float[]{GameRules.wrap(170+i*.5f),i/6f},5,5,ix,iy,.35f,smooth);x+=d[0];y+=d[1];}
            for(int i=0;i<100;i++){float[] d=f.step(new float[]{-100,30},5,5,ix,iy,.35f,smooth);x+=d[0];y+=d[1];}
            near(x,450*(ix?-1:1),.1f);near(y,-150*(iy?-1:1),.1f);
            float[] d=f.step(new float[]{-100,30},5,5,ix,iy,.35f,smooth);near(d[0],0,.001f);near(d[1],0,.001f);
            f.reset();d=f.step(new float[]{50,10},5,5,ix,iy,.35f,smooth);near(d[0],0,.001f);near(d[1],0,.001f);
        }
        GameRules.HeadFilter f=new GameRules.HeadFilter();f.step(new float[]{0,0},5,5,false,false,.35f,.2f);
        for(int i=0;i<200;i++){float[] d=f.step(new float[]{i%2==0?.1f:-.1f,.05f},5,5,false,false,.35f,.2f);near(d[0],0,.001f);near(d[1],0,.001f);}
        for(int x=-55;x<=55;x++)for(int y=-45;y<=45;y++){
            float[] s=GameRules.idle();s[GameRules.MOUSE]=1;s[GameRules.LOOK]=1;s[GameRules.DX]=x;s[GameRules.DY]=y;
            check(GameRules.valid(s));check(GameRules.mouseButtons(s)==0);check(GameRules.mouseKeys(s)==0);
        }
        float[] s=GameRules.idle();s[GameRules.MOUSE]=1;s[GameRules.ACTION]=1;s[GameRules.ACTION_KIND]=1;check(GameRules.mouseButtons(s)==1);s[GameRules.ACTION_KIND]=2;check(GameRules.mouseButtons(s)==2);s[GameRules.ACTION_KIND]=3;check(GameRules.mouseButtons(s)==0);check(GameRules.mouseKeys(s)==16);s[GameRules.MOVE]=1;s[GameRules.MX]=1;s[GameRules.MY]=-1;check(GameRules.mouseKeys(s)==25);s[GameRules.ACTION]=0;check(GameRules.mouseButtons(s)==0);check(GameRules.mouseKeys(s)==9);s[GameRules.MOVE]=0;check(GameRules.mouseKeys(s)==0);s[GameRules.ACTION_KIND]=4;check(!GameRules.valid(s));
        for(int w=300;w<=1400;w+=50)for(int h=400;h<=1200;h+=50)for(boolean fill:new boolean[]{false,true})for(int z=5;z<=15;z++){
            float[] r=GameRules.imageRect(w,h,fill,z/10f);near(r[0]+r[2]/2,w/2f,.002f);near(r[1]+r[3]/2,h/2f,.002f);near(r[2]/r[3],960f/380,.002f);
            float[] p=GameRules.map(w/2f,h/2f,r);near(p[0],480,.002f);near(p[1],190,.002f);
            if(!fill&&z<=10)check(r[2]<=w+.002f&&r[3]<=h+.002f);
        }
        System.out.println("HeadControl OK: "+count+" verificações");
    }
}
