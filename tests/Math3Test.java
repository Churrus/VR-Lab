package br.com.vrlab;
public class Math3Test {
 public static void main(String[] args){
  float[] p=Math3.project(0,0,-2.5f,0,300,300,300,0,0);assert p[0]==300 && p[1]==300;
  float[] l=Math3.project(0,0,-2.5f,-.032f,300,300,300,0,0),r=Math3.project(0,0,-2.5f,.032f,300,300,300,0,0);assert l[0]>300&&r[0]<300;
  float[] near=Math3.project(.8f,0,-1,0,300,300,300,0,0),far=Math3.project(.8f,0,-2.5f,0,300,300,300,0,0);assert near[0]>far[0];
  assert Math3.project(0,0,1,0,300,300,300,0,0)==null;
  float[] rot={0,-1,0,1,0,0,0,0,1};float[] ident=Math3.mul(Math3.transpose(rot),rot);for(int i=0;i<9;i++)assert ident[i]==Math3.identity()[i];
  System.out.println("OK: projeção, distância, disparidade estéreo, plano próximo, rotação");
 }
}
