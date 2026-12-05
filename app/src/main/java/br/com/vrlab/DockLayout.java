package br.com.vrlab;
/** Geometry in head-relative coordinates for the fixed controls and maximized window. */
final class DockLayout {
    static final int H=144, BUTTONS=7;
    static final float DEPTH=2.8f, ASPECT=H/960f;
    static float vertical(float fov){return (float)Math.tan(Math.toRadians(fov/2));}
    static float cameraY(float cameraFov,float cameraAspect){return vertical(cameraFov)/Math.max(1f,cameraAspect);}
    static float dockWidth(float fov,float eyeAspect,float cameraFov){return DEPTH*Math.min(.82f, Math.min(1.55f*vertical(fov)*eyeAspect,1.55f*vertical(cameraFov)));}
    static float dockY(float fov,float cameraFov,float cameraAspect){return -DEPTH*Math.min(.41f,Math.min(.79f*vertical(fov),.82f*cameraY(cameraFov,cameraAspect)));}
    static float keyCenterRatio(float fov,float cameraFov,float cameraAspect){return (dockY(fov,cameraFov,cameraAspect)/DEPTH+.065f)*.55f;}
    static float keyWidthRatio(float fov,float eyeAspect,float cameraFov,float cameraAspect){return Math.min(.90f,Math.min(1.55f*vertical(fov)*eyeAspect,Math.min(1.55f*vertical(cameraFov),(-dockY(fov,cameraFov,cameraAspect)/DEPTH-.085f)*.80f/(256f/960f))));}
    // Reserve the bottom region for the dock, and more space when typing.
    static float[] full(float fov,float eyeAspect,float cameraFov,float cameraAspect,float aspect,float curve,boolean keyboard){
        float d=2.15f, vf=vertical(fov), cw=vertical(cameraFov), ch=cameraY(cameraFov,cameraAspect);
        float top=Math.min(.80f*vf,.83f*ch), bottom=keyboard?Math.min(top*.25f,.06f):Math.max(-.27f,dockY(fov,cameraFov,cameraAspect)/DEPTH+.09f);
        float maxW=2*Math.min(.84f*vf*eyeAspect,.96f*cw);
        // Curved edges move toward the viewer; leave room for curvature, IPD and optical offsets.
        float width=d*.92f*Math.min(maxW,(top-bottom)/aspect);
        return new float[]{width,d,0,d*(top+bottom)*.5f,Math.min(curve,25f)};
    }
    static int button(float x,float y){if(y<35||y>136||x<7||x>=953)return -1;int i=(int)((x-7)/136);return i<BUTTONS&&x<=7+136*i+130?i:-1;}
}
