package br.com.vrlab;
public class WindowLayoutTest {
    static float[] point(Config c,int w,float u,float v){return PanelGeometry.point(u,v,width(c,w),depth(c,w),x(c,w),y(c,w),curve(c,w),aspect(w));}
    static float width(Config c,int w){return w==0?c.width:w==1?c.browserWidth:c.keyboardWidth;}
    static float depth(Config c,int w){return w==0?c.distance:w==1?c.browserDistance:c.keyboardDistance;}
    static float x(Config c,int w){return w==0?c.panelX:w==1?c.browserX:c.keyboardX;}
    static float y(Config c,int w){return w==0?c.panelY:w==1?c.browserY:c.keyboardY;}
    static float curve(Config c,int w){return w==0?c.curvature:w==1?c.browserCurve:c.keyboardCurve;}
    static float aspect(int w){return w==2?256f/960:PanelGeometry.ASPECT;}
    static float[] hit(Config c,int w,float[] dir){return PanelGeometry.hit(dir,width(c,w),depth(c,w),x(c,w),y(c,w),curve(c,w),aspect(w));}
    static boolean inside(float[] p){return p!=null&&p[0]>=-.00001&&p[0]<=1.00001&&p[1]>=-.00001&&p[1]<=1.00001;}
    public static void main(String[] args){Config c=new Config();c.panelX=-1.62f;c.panelY=.22f;c.width=1.25f;
        int n=0;for(int w=0;w<3;w++)for(int i=0;i<=24;i++)for(int j=0;j<=8;j++){
            float u=i/24f,v=j/8f;float[] p=point(c,w,u,v),q=hit(c,w,p);
            if(!inside(q)||Math.abs(q[0]-u)>.0002||Math.abs(q[1]-v)>.0002)throw new AssertionError("UV "+w+" "+u+" "+v);n++;
            for(int k=0;k<3;k++)if(k!=w&&inside(hit(c,k,p)))throw new AssertionError("Default overlap "+w+"/"+k+" "+u+" "+v);
        }
        for(float aspect:new float[]{256f/960,540f/960})for(float width:new float[]{1,2.4f,3.4f})for(float distance:new float[]{1.5f,2.8f,6f,8f})for(float curve:new float[]{0,25,45,100})for(float x:new float[]{-.6f,0,.6f})for(float u:new float[]{0,.2f,.5f,.8f,1})for(float v:new float[]{0,.5f,1}){
            float[] p=PanelGeometry.point(u,v,width,distance,x,-.4f,curve,aspect);float[] q=PanelGeometry.hit(p,width,distance,x,-.4f,curve,aspect);if(!inside(q)||Math.abs(q[0]-u)>.0003||Math.abs(q[1]-v)>.0003)throw new AssertionError("adjusted UV "+java.util.Arrays.toString(q));n++;
        }
        assert c.distance>2.5f&&c.browserDistance>2.5f&&c.keyboardDistance>2.5f;
        assert c.keyboardWidth/c.keyboardDistance>1.6f/2.5f;
        System.out.println("OK: "+n+" window UV checks, default nonoverlap, increased distance and keyboard angular size");
    }
}
