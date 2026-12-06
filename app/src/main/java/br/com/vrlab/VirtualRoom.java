package br.com.vrlab;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import java.util.ArrayList;
import java.util.Comparator;

/** Low-poly rooms in metres, rendered from the same stereo pose as the UI. */
final class VirtualRoom {
    private static final class Face {final float[][] points;final int color;Face(int color,float[]... points){this.points=points;this.color=color;}}
    private static final class Visible {final Path path;final float depth;final int color;Visible(Path p,float d,int c){path=p;depth=d;color=c;}}
    private final ArrayList<Face> apartment=new ArrayList<>(), station=new ArrayList<>();
    private static float[] v(float x,float y,float z){return new float[]{x,y,z};}
    private static void quad(ArrayList<Face> l,int c,float[] a,float[] b,float[] d,float[] e){l.add(new Face(c,a,b,d,e));}
    private static int shade(int c,float s){return 0xff000000|(Math.min(255,(int)((c>>16&255)*s))<<16)|(Math.min(255,(int)((c>>8&255)*s))<<8)|Math.min(255,(int)((c&255)*s));}
    private static void box(ArrayList<Face> l,float x,float y,float z,float w,float h,float d,int c){float X=x+w,Y=y+h,Z=z+d;
        float[] a=v(x,y,z),b=v(X,y,z),e=v(x,Y,z),f=v(X,Y,z),g=v(x,y,Z),i=v(X,y,Z),j=v(x,Y,Z),k=v(X,Y,Z);
        quad(l,shade(c,.74f),a,b,i,g);quad(l,shade(c,1.15f),e,j,k,f);quad(l,c,a,e,f,b);quad(l,shade(c,.83f),g,i,k,j);quad(l,shade(c,.92f),a,g,j,e);quad(l,shade(c,.86f),b,f,k,i);}
    VirtualRoom(){
        // Apartment: timber floor, plaster walls, panoramic blue glazing, sofa and coffee table.
        quad(apartment,0xff78614a,v(-5,-1.4f,-7),v(5,-1.4f,-7),v(5,-1.4f,5),v(-5,-1.4f,5));
        quad(apartment,0xffb9b7ae,v(-5,2,-7),v(5,2,-7),v(5,2,5),v(-5,2,5));
        quad(apartment,0xff9c9c96,v(-5,-1.4f,-7),v(-5,2,-7),v(-5,2,5),v(-5,-1.4f,5));
        quad(apartment,0xff888d91,v(5,-1.4f,-7),v(5,-1.4f,5),v(5,2,5),v(5,2,-7));
        quad(apartment,0xff476981,v(-5,-1.4f,-7),v(5,-1.4f,-7),v(5,2,-7),v(-5,2,-7));
        quad(apartment,0xffa8a49c,v(-5,-1.4f,5),v(5,-1.4f,5),v(5,2,5),v(-5,2,5));
        for(int i=0;i<5;i++){float x=-5+i*2;box(apartment,x,-1.4f,-6.94f,.07f,3.4f,.09f,0xffd2d0c7);}
        box(apartment,-5,-1.4f,-6.9f,10,.55f,.12f,0xffc3c0b7);box(apartment,-5,1.55f,-6.9f,10,.45f,.12f,0xffc3c0b7);
        for(int i=0;i<5;i++){float x=-4.8f+i*2;quad(apartment,0xff647d86,v(x,-.85f,-6.96f),v(x+2,-.85f,-6.96f),v(x+2,.1f,-6.96f),v(x,.7f,-6.96f));}
        box(apartment,-3.8f,-1.39f,-4.5f,2.7f,.43f,1.05f,0xff686c64);box(apartment,-3.8f,-.96f,-4.5f,2.7f,.58f,.23f,0xff8a8d83);box(apartment,-3.8f,-.96f,-4.25f,.22f,.33f,.8f,0xff83867e);box(apartment,-1.32f,-.96f,-4.25f,.22f,.33f,.8f,0xff83867e);
        box(apartment,-.95f,-1.05f,-4.6f,1.9f,.10f,.95f,0xffb79970);for(float x:new float[]{-.87f,.77f})for(float z:new float[]{-4.51f,-3.77f})box(apartment,x,-1.4f,z,.10f,.36f,.10f,0xff463a31);
        box(apartment,3.2f,-1.4f,-5,.65f,.65f,.65f,0xff77766c);box(apartment,3.47f,-.75f,-4.73f,.12f,.85f,.12f,0xff56765a);box(apartment,3.05f,-.2f,-4.95f,.85f,.45f,.7f,0xff4f785f);
        // Station: cool panels, ribs, light strips, view into space and a low-poly planet.
        quad(station,0xff252f40,v(-4,-1.4f,-9),v(4,-1.4f,-9),v(4,-1.4f,6),v(-4,-1.4f,6));
        quad(station,0xff1c2737,v(-4,2,-9),v(4,2,-9),v(4,2,6),v(-4,2,6));
        quad(station,0xff303c4e,v(-4,-1.4f,-9),v(-4,2,-9),v(-4,2,6),v(-4,-1.4f,6));quad(station,0xff303c4e,v(4,-1.4f,-9),v(4,2,-9),v(4,2,6),v(4,-1.4f,6));
        quad(station,0xff070e20,v(-4,-1.4f,-9),v(4,-1.4f,-9),v(4,2,-9),v(-4,2,-9));
        quad(station,0xff354457,v(-4,-1.4f,6),v(4,-1.4f,6),v(4,2,6),v(-4,2,6));
        for(int i=0;i<35;i++){float x=-3.9f+((i*127)%777)/100f,y=-1.3f+((i*53)%310)/100f;quad(station,0xffc6dbef,v(x,y,-8.99f),v(x+.035f,y,-8.99f),v(x+.035f,y+.035f,-8.99f),v(x,y+.035f,-8.99f));}
        float[] center=v(1.8f,.3f,-8.93f);for(int i=0;i<24;i++){double a=i*Math.PI/12,b=(i+1)*Math.PI/12;station.add(new Face(i%4==0?0xff629eb1:0xff326895,center,v(1.8f+1.15f*(float)Math.cos(a),.3f+1.15f*(float)Math.sin(a),-8.93f),v(1.8f+1.15f*(float)Math.cos(b),.3f+1.15f*(float)Math.sin(b),-8.93f)));}
        for(int i=-8;i<=4;i+=3){box(station,-4,-1.4f,i,.25f,3.4f,.24f,0xff617287);box(station,3.75f,-1.4f,i,.25f,3.4f,.24f,0xff617287);box(station,-4,1.8f,i,8,.20f,.24f,0xff566e82);box(station,-3.68f,-1.1f,i,.045f,2.4f,.10f,0xff62cedd);box(station,3.63f,-1.1f,i,.045f,2.4f,.10f,0xff62cedd);}
        box(station,-4,-1.4f,-8.8f,8,.40f,.3f,0xff738297);box(station,-4,1.65f,-8.8f,8,.35f,.3f,0xff738297);
    }
    void draw(Canvas canvas,Paint paint,int mode,float[] view,float[] position,float eye,float focal,float halfW,float halfH,float shift,float distortion){
        ArrayList<Visible> visible=new ArrayList<>();int faceIndex=0;for(Face face:mode==1?apartment:station){int layer=faceIndex++<6?0:1;ArrayList<float[]> polygon=new ArrayList<>();for(float[] point:face.points)polygon.add(SpatialMath.camera(view,position,point[0],point[1],point[2]));
            ArrayList<float[]> clipped=new ArrayList<>();for(int i=0;i<polygon.size();i++){float[] a=polygon.get(i),b=polygon.get((i+1)%polygon.size());boolean ai=a[2]<-.09f,bi=b[2]<-.09f;if(ai)clipped.add(a);if(ai!=bi){float t=(-.091f-a[2])/(b[2]-a[2]);clipped.add(v(a[0]+t*(b[0]-a[0]),a[1]+t*(b[1]-a[1]),-.091f));}}
            if(clipped.size()<3)continue;Path path=new Path();float depth=0;int i=0;for(float[] p:clipped){float[] q=Math3.project(p[0],p[1],p[2],eye,focal,halfW,halfH,shift,distortion);if(q==null)break;if(i++==0)path.moveTo(q[0],q[1]);else path.lineTo(q[0],q[1]);depth+=p[2];}if(i!=clipped.size())continue;path.close();visible.add(new Visible(path,depth/i+(layer==0?-100:0),face.color));}
        visible.sort(Comparator.comparingDouble(a->a.depth));paint.setStyle(Paint.Style.FILL);for(Visible f:visible){paint.setColor(f.color);canvas.drawPath(f.path,paint);}
    }
}
