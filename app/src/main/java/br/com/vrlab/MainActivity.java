package br.com.vrlab;

import android.Manifest;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.Surface;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import android.app.AlertDialog;
import android.graphics.Color;
import android.util.Size;
import androidx.activity.ComponentActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.IntConsumer;

public class MainActivity extends ComponentActivity implements SensorEventListener {
    final Config config=new Config(); Tracking tracking; VRView scene;
    private SensorManager sensors; private Sensor rotationSensor; private ProcessCameraProvider provider;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile float[] current=Math3.identity(), neutral; volatile boolean sensorReady;
    private float[] lockedView, lockedPosition;
    private SpatialCamera spatial; private SpatialMath.Pose spatialOrigin;
    private boolean spatialRequested, spatialStopping, installRequested, cameraBound; private String spatialMessage="3DoF";
    private boolean dialogOpen; private boolean destroyed; private boolean gestureHostResumed;
    private Updater updater; private Button updateButton;
    @Override public void onCreate(Bundle state){super.onCreate(state);android.content.SharedPreferences prefs=getSharedPreferences("vr_sizes",MODE_PRIVATE);config.environment=Math.max(0,Math.min(3,prefs.getInt("environment",0)));config.cameraZoom=Math3.clamp(prefs.getFloat("cameraZoom",1f),.75f,1.5f);config.cameraBrightness=Math3.clamp(prefs.getFloat("cameraBrightness",1f),.5f,1.5f);config.dockScale=Math3.clamp(prefs.getFloat("dock",1f),.60f,1f);config.fullscreenScale=Math3.clamp(prefs.getFloat("full",1f),.55f,1f);loadGeometry(prefs);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);immersive();
        tracking=new Tracking(this,config);scene=new VRView(this,config,tracking);setContentView(scene);updater=new Updater(this);updater.check(false);
        sensors=(SensorManager)getSystemService(SENSOR_SERVICE);rotationSensor=sensors.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR);if(rotationSensor==null)rotationSensor=sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED){startCamera();}else requestPermissions(new String[]{Manifest.permission.CAMERA},10);
    }
    @Override public boolean dispatchKeyEvent(android.view.KeyEvent e){if(scene!=null&&scene.gameKey(e))return true;return super.dispatchKeyEvent(e);}
    @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent e){if(scene!=null&&scene.gameMotion(e))return true;return super.dispatchGenericMotionEvent(e);}
    @Override public void onBackPressed(){if(scene!=null&&scene.backInsideVr())return;super.onBackPressed();}
    void immersive(){getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)immersive();}
    @Override protected void onResume(){super.onResume();gestureHostResumed=true;if(rotationSensor!=null)sensors.registerListener(this,rotationSensor,SensorManager.SENSOR_DELAY_GAME);if(scene!=null)scene.resumeBrowser();if(spatialRequested)startSpatial();else if(!cameraBound&&!spatialStopping)bindCamera();}
    @Override protected void onPause(){gestureHostResumed=false;saveVisuals();stopSpatial();sensors.unregisterListener(this);if(scene!=null)scene.pauseBrowser();super.onPause();}
    @Override protected void onDestroy(){destroyed=true;stopSpatial();if(scene!=null)scene.closeBrowser();if(updater!=null)updater.close();if(provider!=null)provider.unbindAll();worker.execute(tracking::close);worker.shutdown();super.onDestroy();}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==10){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startCamera();else tracking.status="Câmera sem permissão";}}
    private void startCamera(){
        ListenableFuture<ProcessCameraProvider> f=ProcessCameraProvider.getInstance(this);
        f.addListener(()->{if(destroyed)return;try{provider=f.get();bindCamera();}catch(Exception e){tracking.status="Câmera indisponível";}},ContextCompat.getMainExecutor(this));
    }
    @SuppressWarnings("deprecation") private void bindCamera(){if(provider==null||spatial!=null||spatialStopping)return;try{
        provider.unbindAll();cameraBound=false;int w=config.resolution;ImageAnalysis analysis=new ImageAnalysis.Builder().setTargetResolution(new Size(w,w*3/4)).setTargetRotation(getWindowManager().getDefaultDisplay().getRotation()).setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888).setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();
        analysis.setAnalyzer(worker,tracking::analyze);provider.bindToLifecycle(this,CameraSelector.DEFAULT_BACK_CAMERA,analysis);cameraBound=true;
    }catch(Exception e){tracking.status="Falha na câmera: "+e.getClass().getSimpleName();}}
    void cycleEnvironment(){config.environment=(config.environment+1)%4;saveVisuals();}
    void saveVisuals(){android.content.SharedPreferences.Editor e=getSharedPreferences("vr_sizes",MODE_PRIVATE).edit().putInt("environment",config.environment).putFloat("cameraZoom",config.cameraZoom).putFloat("cameraBrightness",config.cameraBrightness).putFloat("dock",config.dockScale).putFloat("full",config.fullscreenScale);
        e.putFloat("distance",config.distance).putFloat("width",config.width).putFloat("curvature",config.curvature).putFloat("browserDistance",config.browserDistance).putFloat("browserWidth",config.browserWidth).putFloat("browserCurve",config.browserCurve).putFloat("appDistance",config.appDistance).putFloat("appWidth",config.appWidth).putFloat("appCurve",config.appCurve).putFloat("keyboardDistance",config.keyboardDistance).putFloat("keyboardWidth",config.keyboardWidth).putFloat("keyboardCurve",config.keyboardCurve).apply();}
    private void loadGeometry(android.content.SharedPreferences p){config.distance=Math3.clamp(p.getFloat("distance",config.distance),1,10);config.width=Math3.clamp(p.getFloat("width",config.width),.7f,3);config.curvature=Math3.clamp(p.getFloat("curvature",config.curvature),0,100);config.browserDistance=Math3.clamp(p.getFloat("browserDistance",config.browserDistance),1.5f,8);config.browserWidth=Math3.clamp(p.getFloat("browserWidth",config.browserWidth),1,3.4f);config.browserCurve=Math3.clamp(p.getFloat("browserCurve",config.browserCurve),0,100);config.appDistance=Math3.clamp(p.getFloat("appDistance",config.appDistance),1.5f,8);config.appWidth=Math3.clamp(p.getFloat("appWidth",config.appWidth),1,3.4f);config.appCurve=Math3.clamp(p.getFloat("appCurve",config.appCurve),0,100);config.keyboardDistance=Math3.clamp(p.getFloat("keyboardDistance",config.keyboardDistance),1.5f,6);config.keyboardWidth=Math3.clamp(p.getFloat("keyboardWidth",config.keyboardWidth),1,3.4f);config.keyboardCurve=Math3.clamp(p.getFloat("keyboardCurve",config.keyboardCurve),0,100);}
    
    String environmentName(){return new String[]{"CLÁSSICO","APARTAMENTO","ESTAÇÃO","CÂMERA"}[config.environment];}
    String spatialStatus(){return spatial!=null?spatial.status:spatialMessage;}
    private void setSpatial(boolean enabled){spatialRequested=enabled;if(enabled)startSpatial();else{spatialMessage="3DoF";stopSpatial();if(!spatialStopping)bindCamera();}}
    private void startSpatial(){if(!gestureHostResumed||destroyed||!spatialRequested||spatialStopping||spatial!=null)return;
        if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){spatialRequested=false;return;}
        try{if(com.google.ar.core.ArCoreApk.getInstance().requestInstall(this,!installRequested)==com.google.ar.core.ArCoreApk.InstallStatus.INSTALL_REQUESTED){installRequested=true;return;}}
        catch(Exception e){spatialRequested=false;spatialMessage="3DoF: ARCore indisponível";android.widget.Toast.makeText(this,spatialMessage,android.widget.Toast.LENGTH_LONG).show();return;}
        if(provider!=null)provider.unbindAll();cameraBound=false;spatialOrigin=null;lockedView=null;lockedPosition=null;spatial=new SpatialCamera(this,tracking,worker);final SpatialCamera next=spatial;int rotation=getWindowManager().getDefaultDisplay().getRotation();
        new android.os.Handler(getMainLooper()).postDelayed(()->{if(spatial==next&&gestureHostResumed&&!destroyed)next.start(rotation);},350);
    }
    private void stopSpatial(){if(spatial==null)return;SpatialCamera old=spatial;spatial=null;spatialStopping=true;spatialOrigin=null;lockedView=null;lockedPosition=null;if(sensorReady)neutral=current;old.stop(()->{spatialStopping=false;if(destroyed||!gestureHostResumed)return;if(spatialRequested)startSpatial();else bindCamera();});}
    void spatialFailed(SpatialCamera source,String message){if(spatial!=source)return;spatialRequested=false;spatialMessage=message+" / 3DoF";stopSpatial();android.widget.Toast.makeText(this,spatialMessage,android.widget.Toast.LENGTH_LONG).show();}
    private SpatialMath.Pose spatialRelative(){SpatialCamera sc=spatial;if(sc==null||sc.pose==null)return null;SpatialMath.Pose now=sc.pose;if(spatialOrigin==null)spatialOrigin=now;return SpatialMath.relative(spatialOrigin,now);}
    float cameraFov(){return spatial!=null&&spatial.horizontalFov>20?spatial.horizontalFov:config.cameraFov;}
    float[] viewPosition(){if(lockedPosition!=null)return lockedPosition;SpatialMath.Pose p=spatialRelative();return p==null?SpatialMath.zero():p.position;}
    @Override public void onSensorChanged(SensorEvent event){float[] raw=new float[9],remap=new float[9];SensorManager.getRotationMatrixFromVector(raw,event.values);int rotation=getWindowManager().getDefaultDisplay().getRotation();int x=SensorManager.AXIS_X,y=SensorManager.AXIS_Y;if(rotation==Surface.ROTATION_90){x=SensorManager.AXIS_Y;y=SensorManager.AXIS_MINUS_X;}else if(rotation==Surface.ROTATION_270){x=SensorManager.AXIS_MINUS_Y;y=SensorManager.AXIS_X;}else if(rotation==Surface.ROTATION_180){x=SensorManager.AXIS_MINUS_X;y=SensorManager.AXIS_MINUS_Y;}SensorManager.remapCoordinateSystem(raw,x,y,remap);current=remap;if(neutral==null)neutral=remap;sensorReady=true;}
    @Override public void onAccuracyChanged(Sensor sensor,int accuracy){}
    boolean gestureHostReady(){return gestureHostResumed&&!destroyed&&!isFinishing()&&!dialogOpen&&(updater==null||!updater.modalOpen());}
    void recenter(){if(sensorReady)neutral=current;if(spatial!=null)spatialOrigin=spatial.pose;if(lockedView!=null){lockedView=Math3.identity();lockedPosition=SpatialMath.zero();}}
    boolean viewLocked(){return lockedView!=null;}
    void toggleViewLock(){if(lockedView==null){lockedPosition=viewPosition();lockedView=viewRotation();}else{if(spatial==null&&sensorReady)neutral=Math3.mul(current,lockedView);lockedView=null;lockedPosition=null;}}
    float[] gameRotation(){float[] n=neutral;return n==null?Math3.identity():Math3.mul(Math3.transpose(current),n);}
    float[] viewRotation(){if(lockedView!=null)return lockedView;SpatialMath.Pose p=spatialRelative();if(p!=null)return Math3.transpose(p.rotation);float[] n=neutral;return n==null?Math3.identity():Math3.mul(Math3.transpose(current),n);}
    private void slider(LinearLayout list,String title,int min,int max,int initial,String suffix,IntConsumer onChange){TextView label=new TextView(this);label.setTextColor(Color.WHITE);label.setText(title+": "+initial+suffix);list.addView(label);SeekBar bar=new SeekBar(this);bar.setMax(max-min);bar.setProgress(initial-min);list.addView(bar);bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){label.setText(title+": "+(p+min)+suffix);onChange.accept(p+min);}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});}
    String updateStatus(){return updater==null?"":updater.panelStatus();}
    void updateUi(){if(updateButton!=null)updateButton.setText("Atualizações • "+updateStatus());}
    void openUpdates(){if(updater!=null){scene.resetGestures();updater.open();}}
    @Override protected void onActivityResult(int r,int c,android.content.Intent data){super.onActivityResult(r,c,data);if(updater!=null&&r==Updater.INSTALL_PERMISSION)updater.permissionReturned();}
    void settings(){if(dialogOpen||isFinishing())return;dialogOpen=true;int oldResolution=config.resolution;ScrollView scroll=new ScrollView(this);LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);list.setPadding(24,8,24,8);scroll.addView(list);
        TextView intro=new TextView(this);intro.setText("V0.8.1 • Calibre fora do headset. Abra os ajustes pela barra inferior. Aponte o indicador e faça pinça para ativar os botões.");intro.setTextColor(Color.LTGRAY);list.addView(intro);
        updateButton=new Button(this);updateUi();updateButton.setOnClickListener(v->openUpdates());list.addView(updateButton);
        TextView envTitle=new TextView(this);envTitle.setText("Ambiente 3D / realidade mista");list.addView(envTitle);
        Spinner environment=new Spinner(this);environment.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Clássico","Apartamento","Estação espacial","Realidade mista (câmera)"}));environment.setSelection(config.environment);environment.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> parent,View v,int pos,long id){config.environment=pos;saveVisuals();}public void onNothingSelected(android.widget.AdapterView<?> p){}});list.addView(environment);
        Switch spatialSwitch=new Switch(this);spatialSwitch.setText("6DoF experimental (Google ARCore; use sentado)");spatialSwitch.setChecked(spatialRequested);list.addView(spatialSwitch);
        slider(list,"Zoom da câmera",75,150,Math.round(config.cameraZoom*100),"%",v->{config.cameraZoom=v/100f;saveVisuals();});
        slider(list,"Luminosidade da câmera",50,150,Math.round(config.cameraBrightness*100),"%",v->{config.cameraBrightness=v/100f;saveVisuals();});
        Switch stereo=new Switch(this);stereo.setText("Modo estéreo (VR Box)");stereo.setChecked(config.stereo);stereo.setOnCheckedChangeListener((b,v)->config.stereo=v);list.addView(stereo);
        slider(list,"Tamanho da barra inferior",60,100,Math.round(config.dockScale*100),"%",v->{config.dockScale=v/100f;getSharedPreferences("vr_sizes",MODE_PRIVATE).edit().putFloat("dock",config.dockScale).apply();});
        slider(list,"Tamanho da tela cheia",55,100,Math.round(config.fullscreenScale*100),"%",v->{config.fullscreenScale=v/100f;getSharedPreferences("vr_sizes",MODE_PRIVATE).edit().putFloat("full",config.fullscreenScale).apply();});
        slider(list,"Distância do menu (cm)",100,1000,Math.round(config.distance*100),"",v->config.distance=v/100f);
        slider(list,"Curvatura total (0 = plano)",0,100,Math.round(config.curvature),"°",v->config.curvature=v);
        slider(list,"Largura do painel (cm)",70,300,Math.round(config.width*100),"",v->config.width=v/100f);
        slider(list,"Distância do navegador (cm)",150,800,Math.round(config.browserDistance*100),"",v->config.browserDistance=v/100f);
        slider(list,"Largura do navegador (cm)",100,340,Math.round(config.browserWidth*100),"",v->config.browserWidth=v/100f);
        slider(list,"Curvatura do navegador",0,100,Math.round(config.browserCurve),"°",v->config.browserCurve=v);
        slider(list,"Distância dos apps Android (cm)",150,800,Math.round(config.appDistance*100),"",v->config.appDistance=v/100f);
        slider(list,"Largura dos apps Android (cm)",100,340,Math.round(config.appWidth*100),"",v->config.appWidth=v/100f);
        slider(list,"Curvatura dos apps Android",0,100,Math.round(config.appCurve),"°",v->config.appCurve=v);
        slider(list,"Distância do teclado (cm)",150,600,Math.round(config.keyboardDistance*100),"",v->config.keyboardDistance=v/100f);
        slider(list,"Largura do teclado (cm)",100,340,Math.round(config.keyboardWidth*100),"",v->config.keyboardWidth=v/100f);
        slider(list,"Curvatura do teclado",0,100,Math.round(config.keyboardCurve),"°",v->config.keyboardCurve=v);
        slider(list,"Campo de visão vertical",45,110,Math.round(config.fov),"°",v->config.fov=v);
        slider(list,"IPD virtual",50,75,Math.round(config.ipd)," mm",v->config.ipd=v);
        slider(list,"Centro óptico (ajuste horizontal)",-15,15,Math.round(config.lensShift*100),"%",v->config.lensShift=v/100f);
        slider(list,"Distorção radial (experimental)",-20,35,Math.round(config.distortion*100),"",v->config.distortion=v/100f);
        slider(list,"FOV horizontal da câmera",40,100,Math.round(config.cameraFov),"°",v->config.cameraFov=v);
        slider(list,"Correção horizontal da mão",-25,25,Math.round(config.cameraX*100),"%",v->config.cameraX=v/100f);
        slider(list,"Correção vertical da mão",-25,25,Math.round(config.cameraY*100),"%",v->config.cameraY=v/100f);
        slider(list,"Suavização",0,85,Math.round(config.smoothing),"%",v->config.smoothing=v);
        slider(list,"Predição",0,35,Math.round(config.prediction)," ms",v->config.prediction=v);
        Switch metrics=new Switch(this);metrics.setText("Indicadores de desempenho");metrics.setChecked(config.metrics);metrics.setOnCheckedChangeListener((b,v)->config.metrics=v);list.addView(metrics);
        Switch gpu=new Switch(this);gpu.setText("GPU (desligado = CPU)");gpu.setChecked(config.gpu);gpu.setOnCheckedChangeListener((b,v)->config.gpu=v);list.addView(gpu);
        Switch two=new Switch(this);two.setText("Rastrear duas mãos");two.setChecked(config.hands==2);two.setOnCheckedChangeListener((b,v)->config.hands=v?2:1);list.addView(two);
        Switch res=new Switch(this);res.setText("Resolução 640 × 480 (desligado = 320 × 240)");res.setChecked(config.resolution==640);res.setOnCheckedChangeListener((b,v)->config.resolution=v?640:320);list.addView(res);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("VR Lab • Ajustes").setView(scroll).setPositiveButton("Voltar ao VR",(a,b)->{}).setNeutralButton("Recentralizar",(a,b)->scene.center()).create();d.setOnDismissListener(x->{dialogOpen=false;updateButton=null;saveVisuals();if(spatialRequested!=spatialSwitch.isChecked())setSpatial(spatialSwitch.isChecked());else if(oldResolution!=config.resolution)bindCamera();immersive();scene.resetGestures();});d.show();
    }
}
