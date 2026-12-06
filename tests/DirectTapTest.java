package br.com.vrlab;
public final class DirectTapTest {
 static int n; static void check(boolean b){if(!b)throw new AssertionError("case "+(n+1));n++;}
 public static void main(String[] args){
  for(int w=300;w<=1000;w+=100)for(int h=400;h<=1000;h+=100)for(boolean fill:new boolean[]{false,true})for(float z:new float[]{.5f,1f,1.5f}){
   float[] r=GameRules.imageRect(w,h,fill,z);GameRules.DirectTap t=new GameRules.DirectTap();
   check(t.offer(w/2f,h/2f,r,1000));float[] q=t.pending(1200);check(q!=null&&Math.abs(q[0]-480)<.01f&&Math.abs(q[1]-190)<.01f);
   check(!t.offer(w/2f,h/2f,r,1200));t.sent();check(t.pending(1201)==null);check(t.waiting(true));check(!t.offer(w/2f,h/2f,r,1250));check(!t.waiting(false));
   check(t.offer(w/2f,h/2f,r,1300));check(t.pending(1801)==null);check(t.offer(w/2f,h/2f,r,1900));t.reset();check(t.pending(1901)==null);check(!t.waiting(false));
   check(!t.offer(r[0]-1,r[1],r,2000));check(!t.offer(r[0],r[1]-1,r,2000));check(!t.offer(Float.NaN,h/2f,r,2000));
  }
  System.out.println("DirectTap OK: "+n+" verificações");
 }
}
