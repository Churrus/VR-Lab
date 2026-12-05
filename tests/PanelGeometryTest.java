package br.com.vrlab;
public class PanelGeometryTest {
 public static void main(String[] args){
  int checks=0;
  for(float w:new float[]{.7f,1.6f,3f})for(float d:new float[]{1,2.5f,10})for(float curve:new float[]{0,10,45,75,100})for(float cx:new float[]{-.3f,0,.3f})for(float cy:new float[]{-.3f,.05f,.3f})for(float u:new float[]{0,.1f,.5f,.9f,1})for(float v:new float[]{0,.5f,1}){
   float[] p=PanelGeometry.point(u,v,w,d,cx,cy,curve);float[] hit=PanelGeometry.hit(p,w,d,cx,cy,curve);
   if(hit==null||Math.abs(hit[0]-u)>.0002||Math.abs(hit[1]-v)>.0002)throw new AssertionError("UV error w="+w+" d="+d+" curve="+curve+" cx="+cx+" u="+u+" v="+v+" hit="+java.util.Arrays.toString(hit));checks++;
  }
  float[] edge=PanelGeometry.point(1,.5f,1.6f,2.5f,0,0,45);assert edge[2]>-2.5f;
  assert PanelGeometry.hit(new float[]{0,0,1},1.6f,2.5f,0,0,45)==null;
  System.out.println("OK: "+checks+" inversões ponto-raio (curvo/plano), extremos, raio para trás");
 }
}
