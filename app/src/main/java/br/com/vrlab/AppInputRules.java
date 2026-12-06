package br.com.vrlab;

/** Pure rules shared by the VR gesture host and external touch dispatcher. */
final class AppInputRules {
    private static final int TOUCH_SLOP=24;
    static boolean allowGestures(boolean hostReady,boolean visible,boolean focused,boolean externalActive){
        return hostReady&&visible&&(focused||externalActive);
    }
    static boolean isDrag(int x,int y,int x2,int y2){
        int dx=x2-x,dy=y2-y;
        return dx*dx+dy*dy>=TOUCH_SLOP*TOUCH_SLOP;
    }
}
