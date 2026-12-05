package br.com.vrlab;
final class Config {
    volatile float distance=2.5f, width=1.6f, fov=80f, ipd=64f, lensShift=0f, distortion=0f;
    volatile float cameraFov=68f, cameraX=0f, cameraY=0f, smoothing=35f, prediction=15f;
    volatile int hands=2, resolution=640;
    volatile boolean gpu=true, stereo=true;
}
