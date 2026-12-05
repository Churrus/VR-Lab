package br.com.vrlab;
public class DockLayoutTest {
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static float[] rotation(double t){return new float[]{(float)Math.cos(t),0,(float)Math.sin(t),0,1,0,-(float)Math.sin(t),0,(float)Math.cos(t)};}
 static int checks=0;
 static void uv(float[] geo,float aspect,float u,float v,float[] view){
  float[] p=PanelGeometry.point(u,v,geo[0],geo[1],geo[2],geo[3],geo[4],aspect);
  float[] world=Math3.vec(Math3.transpose(view),p[0],p[1],p[2]);
  float[] ray=Math3.vec(view,world[0],world[1],world[2]);
  float[] h=PanelGeometry.hit(ray,geo[0],geo[1],geo[2],geo[3],geo[4],aspect);
  check(h!=null&&Math.abs(h[0]-u)<.0003&&Math.abs(h[1]-v)<.0003,"Head relative UV");checks++;
 }
 public static void main(String[] args){
  Config c=new Config();check(c.appDistance<c.browserDistance,"Closer Android app");
  for(float fov:new float[]{45,65,80,110})for(float eye:new float[]{.8f,1.1f,1.4f,2.1f})for(float cam:new float[]{40,68,100})for(float ca:new float[]{1.33f,1.78f}){
   float[] dock={DockLayout.dockWidth(fov,eye,cam),DockLayout.DEPTH,0,DockLayout.dockY(fov,cam,ca),18};
   for(float a:new float[]{380f/960,540f/960})for(boolean keyboard:new boolean[]{false,true}){
    float[] full=DockLayout.full(fov,eye,cam,ca,a,45,keyboard);check(full[0]>0&&full[1]>0,"Positive fullscreen dimensions");
    for(float u:new float[]{.05f,.25f,.5f,.75f,.95f})for(float v:new float[]{.05f,.5f,.95f})for(double yaw:new double[]{0,.6,-1.2,2.5}){uv(dock,DockLayout.ASPECT,u,v,rotation(yaw));uv(full,a,u,v,rotation(yaw));}
    float[] top=PanelGeometry.point(.5f,0,full[0],full[1],0,full[3],full[4],a);float[] bottom=PanelGeometry.point(.5f,1,full[0],full[1],0,full[3],full[4],a);
    float[] dockTop=PanelGeometry.point(.5f,0,dock[0],dock[1],0,dock[3],dock[4],DockLayout.ASPECT);
    check(bottom[1]/-bottom[2]>dockTop[1]/-dockTop[2],"Fullscreen/dock center separation");
    if(keyboard)check(bottom[1]/-bottom[2]>0,"Keyboard clearance");
   }
  }
  for(int i=0;i<7;i++){check(DockLayout.button(7+136*i+65,85)==i,"button center");check(DockLayout.button(7+136*i+65,20)==-1,"status noninteractive");}
  float[] g=DockLayout.full(80,1.1f,68,4f/3f,380f/960,40,false);
  check(g[0]/g[1]>c.appWidth/c.appDistance,"Fullscreen larger at default FOV");
  float[] cur=rotation(.7),locked=rotation(-.3),neutral=Math3.mul(cur,locked),actual=Math3.mul(Math3.transpose(cur),neutral);for(int i=0;i<9;i++)check(Math.abs(actual[i]-locked[i])<1e-5,"Unlock no jump");
  System.out.println("OK: "+checks+" dock/fullscreen UV checks; buttons, separation, zoom and lock/unlock rotation");
 }
}
