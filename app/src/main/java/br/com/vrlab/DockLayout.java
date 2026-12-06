package br.com.vrlab;
/** Geometry in head-relative coordinates for the fixed controls and maximized window. */
final class DockLayout {
    static final int H=204, BUTTONS=7, BUTTON_TOP=40, BUTTON_BOTTOM=196;
    static final float DEPTH=2.8f, ASPECT=H/960f;
    static float vertical(float fov){return (float)Math.tan(Math.toRadians(fov/2));}
    static float cameraY(float cameraFov,float cameraAspect){return vertical(cameraFov)/Math.max(1f,cameraAspect);}
    static float dockWidth(float fov,float eyeAspect,float cameraFov,float cameraAspect,float scale){
        float vf=vertical(fov),cw=vertical(cameraFov),ch=cameraY(cameraFov,cameraAspect);
        return DEPTH*Math.min(1.20f,Math.min(1.75f*vf*eyeAspect,Math.min(1.78f*cw,1.05f*Math.min(vf,ch)/ASPECT)))*Math3.clamp(scale,.60f,1f);
    }
    static float dockY(float fov,float eyeAspect,float cameraFov,float cameraAspect,float scale){
        float half=dockWidth(fov,eyeAspect,cameraFov,cameraAspect,scale)/DEPTH*ASPECT*.5f;
        return DEPTH*(-.86f*Math.min(vertical(fov),cameraY(cameraFov,cameraAspect))+half);
    }
    static float dockTop(float fov,float eyeAspect,float cameraFov,float cameraAspect,float scale){
        // Curvature can move the edge closer. Use the conservative upper extent.
        float w=dockWidth(fov,eyeAspect,cameraFov,cameraAspect,scale),y=dockY(fov,eyeAspect,cameraFov,cameraAspect,scale);
        float top=y+w*ASPECT*.5f, edgeZ=PanelGeometry.point(0,0,w,DEPTH,0,y,18,ASPECT)[2];
        return Math.max(top/DEPTH,top/-edgeZ);
    }
    static float keyWidthRatio(float fov,float eyeAspect,float cameraFov,float cameraAspect,float dockScale){
        return Math.min(.95f,Math.min(1.60f*vertical(fov)*eyeAspect,1.55f*vertical(cameraFov)));
    }
    static float keyCenterRatio(float fov,float eyeAspect,float cameraFov,float cameraAspect,float dockScale,float widthRatio){
        return dockTop(fov,eyeAspect,cameraFov,cameraAspect,dockScale)+.035f+widthRatio*(256f/960f)*.5f;
    }
    // Fullscreen uses the optical viewport rather than the narrower tracking-camera FOV.
    // The dock remains within the tracking-camera reach; reduce fullscreen scale if necessary.
    static float[] full(float fov,float eyeAspect,float cameraFov,float cameraAspect,float aspect,float curve,boolean keyboard,float dockScale,float fullScale){
        float d=2.15f,vf=vertical(fov),top=.86f*vf;
        float bottom=dockTop(fov,eyeAspect,cameraFov,cameraAspect,dockScale)+.035f;
        if(keyboard){
            float k=keyWidthRatio(fov,eyeAspect,cameraFov,cameraAspect,dockScale);
            bottom=Math.max(.045f,keyCenterRatio(fov,eyeAspect,cameraFov,cameraAspect,dockScale,k)+k*(256f/960f)*.55f+.035f);
        }
        float maxW=1.72f*vf*eyeAspect;
        float width=d*Math.min(maxW,Math.max(.05f,(top-bottom)/aspect))*Math3.clamp(fullScale,.55f,1f);
        // Anchor bottom above controls even when reducing the scale. Center in available region.
        float y=d*(top+bottom)*.5f;
        return new float[]{width,d,0,y,Math.min(curve,14f)};
    }
    static int button(float x,float y){if(y<BUTTON_TOP||y>BUTTON_BOTTOM||x<7||x>=953)return -1;int i=(int)((x-7)/136);return i<BUTTONS&&x<=7+136*i+130?i:-1;}
}
