package br.com.vrlab;
interface IAppBridge {
    String launch(int displayId, String component) = 1;
    String gesture(int displayId, int x, int y, int x2, int y2, int duration) = 2;
    String key(int displayId, int code) = 3;
    String text(int displayId, String value) = 4;
    void destroy() = 16777114;
}
