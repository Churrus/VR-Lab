package br.com.vrlab;
public final class DualWindowTest {
    static boolean inside(float[] v){return v!=null&&v[0]>=0&&v[0]<=1&&v[1]>=0&&v[1]<=1;}
    public static void main(String[] args){Config c=new Config();float bx=-.48f*c.browserDistance,ax=.48f*c.appDistance,by=.45f,ay=.40f;int n=0;for(int i=0;i<=24;i++)for(int j=0;j<=8;j++){float u=i/24f,v=j/8f;float[] web=PanelGeometry.point(u,v,c.browserWidth,c.browserDistance,bx,by,c.browserCurve),app=PanelGeometry.point(u,v,c.appWidth,c.appDistance,ax,ay,c.appCurve);if(inside(PanelGeometry.hit(web,c.appWidth,c.appDistance,ax,ay,c.appCurve))||inside(PanelGeometry.hit(app,c.browserWidth,c.browserDistance,bx,by,c.browserCurve)))throw new AssertionError("default windows overlap");n+=2;}System.out.println("OK: "+n+" raios de janelas lado a lado sem sobreposição padrão");}
}
