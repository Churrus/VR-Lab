package br.com.vrlab;

/** Panel coordinates: normalized UV, a cylindrical arc of width w, centered at (cx,cy,-d). */
final class PanelGeometry {
    static final float ASPECT=540f/960f;
    static float[] point(float u,float v,float w,float d,float cx,float cy,float degrees){
        return point(u,v,w,d,cx,cy,degrees,ASPECT);
    }
    static float[] point(float u,float v,float w,float d,float cx,float cy,float degrees,float aspect){
        double a=Math.toRadians(degrees), s=(u-.5)*w;
        double x=s,z=-d;
        if(a>.001){double r=w/a,t=s/r;x=r*Math.sin(t);z+=r*(1-Math.cos(t));}
        return new float[]{(float)(cx+x),cy+(.5f-v)*w*aspect,(float)z};
    }
    // Ray originates at viewer, points in world coordinates; intersect the same curved surface we draw.
    static float[] hit(float[] dir,float w,float d,float cx,float cy,float degrees){
        return hit(dir,w,d,cx,cy,degrees,ASPECT);
    }
    static float[] hit(float[] dir,float w,float d,float cx,float cy,float degrees,float aspect){
        if(dir[2]>=-.001f)return null;
        double a=Math.toRadians(degrees), t=-d/dir[2];
        double u;
        if(a<=.001){u=(dir[0]*t-cx)/w+.5;}
        else {
            double r=w/a, cz=r-d;
            double dx=dir[0],dz=dir[2],x0=cx;
            double A=dx*dx+dz*dz;
            double B=-2*(dx*x0+dz*cz), C=x0*x0+cz*cz-r*r;
            double disc=B*B-4*A*C;if(disc<0)return null;
            double root=Math.sqrt(disc), t1=(-B-root)/(2*A), t2=(-B+root)/(2*A);
            // Back half of the cylinder, not the opposite arc towards the viewer.
            t=Double.NaN;u=Double.NaN;
            for(double candidate:new double[]{t1,t2}){
                if(candidate<=0)continue;
                double theta=Math.atan2(dir[0]*candidate-cx,cz-dir[2]*candidate);
                if(Math.abs(theta)<=a/2+1e-4){t=candidate;u=theta/a+.5;break;}
            }
            if(Double.isNaN(t))return null;
        }
        return new float[]{(float)u,(float)(.5-(dir[1]*t-cy)/(w*aspect))};
    }
    static float[] plane(float[] dir,float distance){if(dir[2]>=-.03f)return null;float t=-distance/dir[2];return new float[]{dir[0]*t,dir[1]*t};}
}
