package br.com.vrlab;
/** A pose has a local-to-world row-major rotation and a position in metres. */
final class SpatialMath {
    static final class Pose {
        final float[] rotation, position;
        Pose(float[] r,float[] p){rotation=r;position=p;}
    }
    static Pose relative(Pose origin,Pose current){
        float[] inv=Math3.transpose(origin.rotation),p=current.position,o=origin.position;
        return new Pose(Math3.mul(inv,current.rotation),Math3.vec(inv,p[0]-o[0],p[1]-o[1],p[2]-o[2]));
    }
    static float[] camera(float[] view,float[] position,float x,float y,float z){return Math3.vec(view,x-position[0],y-position[1],z-position[2]);}
    static float[] zero(){return new float[]{0,0,0};}
}
