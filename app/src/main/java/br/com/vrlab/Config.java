package br.com.vrlab;
final class Config {
    volatile float distance=3.2f, width=1.85f, fov=80f, ipd=64f, lensShift=0f, distortion=0f;
    volatile float cameraFov=68f, cameraX=0f, cameraY=0f, smoothing=35f, prediction=15f;
    volatile int hands=2, resolution=640;
    volatile float panelX=0f, panelY=.05f, curvature=45f;
    // Independent window geometry, in virtual metres.
    volatile float browserDistance=3.4f, browserWidth=2.4f, browserX=.55f, browserY=.48f, browserCurve=45f;
    volatile float keyboardDistance=2.8f, keyboardWidth=2.4f, keyboardX=.4f, keyboardY=-.65f, keyboardCurve=25f;
    volatile float appDistance=2.55f, appWidth=2.45f, appX=0f, appY=.40f, appCurve=40f;
    volatile float dockScale=1f, fullscreenScale=1f;
    volatile int environment=0; // 0 grid, 1 apartment, 2 station, 3 camera
    volatile float cameraZoom=1f, cameraBrightness=1f;
    volatile boolean gpu=true, stereo=true, metrics=true, showHands=true;
}
