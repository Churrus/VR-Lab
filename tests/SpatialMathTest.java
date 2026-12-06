package br.com.vrlab;
public final class SpatialMathTest {
    static void near(float a,float b){if(Math.abs(a-b)>.0005f)throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){int n=0;float[] I=Math3.identity(), r={0,0,1,0,1,0,-1,0,0};
        SpatialMath.Pose a=new SpatialMath.Pose(r,new float[]{1,2,3}),b=new SpatialMath.Pose(r,new float[]{2,2,3});SpatialMath.Pose rel=SpatialMath.relative(a,b);near(rel.position[0],0);near(rel.position[2],1);for(int i=0;i<9;i++)near(rel.rotation[i],I[i]);
        for(float x:new float[]{-.5f,0,.5f})for(float y:new float[]{-.2f,0,.2f})for(float z:new float[]{-.3f,0,.3f})for(float w:new float[]{1,2.4f,3.4f})for(float d:new float[]{2,3,5})for(float curve:new float[]{0,25,45,100})for(float u:new float[]{0,.1f,.5f,.9f,1})for(float v:new float[]{0,.5f,1}){
            float[] p=PanelGeometry.point(u,v,w,d,0,.3f,curve,.5625f),origin={x,y,z},ray={p[0]-x,p[1]-y,p[2]-z};float[] h=PanelGeometry.hitFrom(origin,ray,w,d,0,.3f,curve,.5625f);if(h==null)throw new AssertionError("ray missed");near(h[0],u);near(h[1],v);n++;}
        float[] p=SpatialMath.camera(I,new float[]{1,2,3},1,2,0);near(p[0],0);near(p[1],0);near(p[2],-3);float[] h=PanelGeometry.planeFrom(new float[]{1,2,1},new float[]{0,0,-1},3);near(h[0],1);near(h[1],2);assert PanelGeometry.planeFrom(new float[]{0,0,-4},new float[]{0,0,-1},3)==null;
        System.out.println("OK: "+n+" raios de origem deslocada, pose relativa e plano");
    }
}
