package br.com.vrlab;
final class Math3 {
    static float clamp(float x,float lo,float hi){return Math.max(lo,Math.min(hi,x));}
    static float[] identity(){return new float[]{1,0,0,0,1,0,0,0,1};}
    static float[] transpose(float[] a){return new float[]{a[0],a[3],a[6],a[1],a[4],a[7],a[2],a[5],a[8]};}
    static float[] mul(float[] a,float[] b){float[] c=new float[9];for(int i=0;i<3;i++)for(int j=0;j<3;j++)for(int k=0;k<3;k++)c[i*3+j]+=a[i*3+k]*b[k*3+j];return c;}
    static float[] vec(float[] a,float x,float y,float z){return new float[]{a[0]*x+a[1]*y+a[2]*z,a[3]*x+a[4]*y+a[5]*z,a[6]*x+a[7]*y+a[8]*z};}
    static float dist(float[] a,float[] b){float x=a[0]-b[0],y=a[1]-b[1],z=a[2]-b[2];return (float)Math.sqrt(x*x+y*y+z*z);}
    static float[] project(float x,float y,float z,float eye,float f,float halfWidth,float halfHeight,float shift,float k){
        if(z>=-.07f)return null;
        float nx=(x-eye)*f/(-z)/halfWidth,ny=-y*f/(-z)/halfHeight;
        float r2=Math.min(4,nx*nx+ny*ny);
        float warp=1+k*r2;
        return new float[]{halfWidth*(1+nx*warp)+shift,halfHeight*(1+ny*warp)};
    }
}
