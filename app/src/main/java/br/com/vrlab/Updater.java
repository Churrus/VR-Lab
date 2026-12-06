package br.com.vrlab;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Public GitHub releases only; no tokens. Network and file IO never run on the VR render thread. */
final class Updater {
    static final int INSTALL_PERMISSION=31;
    private static final String API="https://api.github.com/repos/Churrus/VR-Lab/releases/latest";
    private final MainActivity a;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private volatile boolean closed;
    // All remaining UI state is accessed only on the main thread.
    private boolean busy,interactive,promptOpen;
    private String status="Verificando...";
    private Release available;
    private File pending;
    private static final class Release {
        final String tag,version,digest;final long code,size;
        Release(String t,String v,String d,long c,long s){tag=t;version=v;digest=d;code=c;size=s;}
    }
    Updater(MainActivity a){this.a=a;}
    String panelStatus(){return status;}
    boolean modalOpen(){return promptOpen;}
    void close(){closed=true;io.shutdownNow();}
    private void ui(Runnable r){if(!closed)a.runOnUiThread(()->{if(!closed&&!a.isFinishing()&&!a.isDestroyed())r.run();});}
    private void state(String s){status=s;a.updateUi();}
    private void message(String s){Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
    void open(){if(closed||promptOpen)return;if(busy){interactive=true;message("Verificação ou download em andamento. Retire o headset.");return;}if(pending!=null&&pending.isFile()){install();return;}if(available!=null){offer();return;}check(true);}
    void check(boolean manual){if(closed)return;if(busy){interactive|=manual;return;}busy=true;interactive=manual;state("Verificando...");io.execute(()->{
        try{Release found=find();ui(()->{busy=false;available=found;boolean show=interactive;interactive=false;state(found==null?"Em dia":("Nova versão "+found.version));if(show){if(found==null)message("Você já está na versão mais recente publicada.");else offer();}});}
        catch(FileNotFoundException e){ui(()->{busy=false;available=null;boolean show=interactive;interactive=false;state("Sem release publicado");if(show)message("Ainda não existe uma versão publicada no GitHub Releases.");});}
        catch(Exception e){ui(()->{busy=false;boolean show=interactive;interactive=false;state("Falha na consulta");if(show)message("Não foi possível verificar a atualização. Confira a internet e tente novamente.");});}
    });}
    private Release find()throws Exception{
        JSONObject latest=new JSONObject(read(API));String tag=latest.getString("tag_name");
        if(!UpdateRules.validTag(tag)||latest.optBoolean("draft")||latest.optBoolean("prerelease"))throw new IOException("Release inválido");
        JSONObject meta=new JSONObject(read(UpdateRules.url(tag,"update.json")));
        String v=meta.getString("versionName"),d=meta.getString("sha256");long code=meta.getLong("versionCode"),size=meta.getLong("size");
        if(!tag.equals("v"+v)||!a.getPackageName().equals(meta.getString("packageName"))||!UpdateRules.validDigest(d)||!UpdateRules.validSize(size))throw new IOException("Metadados inválidos");
        long local=a.getPackageManager().getPackageInfo(a.getPackageName(),0).getLongVersionCode();
        return UpdateRules.newer(code,local)?new Release(tag,v,d,code,size):null;
    }
    private HttpURLConnection connect(String address)throws IOException{
        URL url=new URL(address);
        for(int i=0;i<6;i++){
            String host=url.getHost();
            if(!"https".equals(url.getProtocol())||!(host.equals("api.github.com")||host.equals("github.com")||host.equals("release-assets.githubusercontent.com")||host.equals("objects.githubusercontent.com")))throw new IOException("Destino de download inválido");
            HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(30000);c.setRequestProperty("User-Agent","VR-Lab-Android");c.setRequestProperty("Accept-Encoding","identity");
            int code=c.getResponseCode();
            if(code>=300&&code<400){String location=c.getHeaderField("Location");c.disconnect();if(location==null)throw new IOException("Redirecionamento inválido");url=new URL(url,location);continue;}
            if(code==404){c.disconnect();throw new FileNotFoundException();}if(code!=200){c.disconnect();throw new IOException("HTTP "+code);}return c;
        }throw new IOException("Redirecionamentos excessivos");
    }
    private String read(String address)throws IOException{
        HttpURLConnection c=connect(address);try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>1024*1024)throw new IOException("Resposta excessiva");out.write(b,0,n);}return out.toString(StandardCharsets.UTF_8.name());
        }finally{c.disconnect();}
    }
    private void offer(){if(available==null||promptOpen||busy)return;Release release=available;promptOpen=true;
        AlertDialog d=new AlertDialog.Builder(a).setTitle("VR Lab "+release.version).setMessage("Nova versão disponível. Retire o celular do headset para atualizar. O Android pedirá confirmação da instalação.").setNegativeButton("Depois",null).setPositiveButton("Baixar e instalar",(x,y)->download(release)).create();d.setOnDismissListener(x->promptOpen=false);d.show();}
    private void download(Release release){if(busy||closed)return;busy=true;interactive=false;state("Baixando atualização...");io.execute(()->{
        File dir=new File(a.getCacheDir(),"updates"),tmp=new File(dir,"download.part"),apk=new File(dir,"VR-Lab.apk");
        try{if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Sem armazenamento");if(apk.exists()&&!apk.delete())throw new IOException("Arquivo em uso");MessageDigest sha=MessageDigest.getInstance("SHA-256");long total=0;int last=-1;
            HttpURLConnection c=connect(UpdateRules.url(release.tag,"VR-Lab.apk"));try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){
                byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1){if(closed||Thread.currentThread().isInterrupted())throw new InterruptedIOException();total+=n;if(total>release.size||total>UpdateRules.LIMIT)throw new IOException("Tamanho incorreto");sha.update(b,0,n);out.write(b,0,n);int progress=(int)(total*100/release.size);if(progress/10!=last){last=progress/10;ui(()->state("Baixando "+progress+"%"));}}out.getFD().sync();
            }finally{c.disconnect();}
            if(total!=release.size||!UpdateRules.matches(release.digest,sha.digest()))throw new IOException("Integridade incorreta");
            if(!tmp.renameTo(apk))throw new IOException("Falha ao salvar APK");
            verify(apk,release);ui(()->{busy=false;interactive=false;pending=apk;state("Pronto para instalar");install();});
        }catch(Exception e){tmp.delete();apk.delete();ui(()->{busy=false;interactive=false;state("Falha na atualização");message(e instanceof SecurityException?"Assinatura incompatível. Instale manualmente a versão oficial assinada uma única vez.":"Download ou verificação falhou. Tente novamente.");});}
    });}
    private void verify(File apk,Release r)throws Exception{
        PackageManager pm=a.getPackageManager();PackageInfo installed=pm.getPackageInfo(a.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
        PackageInfo next=pm.getPackageArchiveInfo(apk.getAbsolutePath(),PackageManager.GET_SIGNING_CERTIFICATES);
        if(next==null||!a.getPackageName().equals(next.packageName)||next.getLongVersionCode()!=r.code||!r.version.equals(next.versionName)||!UpdateRules.newer(r.code,installed.getLongVersionCode()))throw new SecurityException("Pacote incompatível");
        if(installed.signingInfo==null||next.signingInfo==null)throw new SecurityException("Assinatura ausente");
        Signature[] old=installed.signingInfo.getApkContentsSigners(),newer=next.signingInfo.getApkContentsSigners();
        if(old==null||newer==null||old.length==0||!new HashSet<>(Arrays.asList(old)).equals(new HashSet<>(Arrays.asList(newer))))throw new SecurityException("Assinatura diferente");
    }
    private void install(){if(pending==null||!pending.isFile())return;try{
        if(!a.getPackageManager().canRequestPackageInstalls()){
            if(promptOpen)return;promptOpen=true;AlertDialog d=new AlertDialog.Builder(a).setTitle("Permissão do Android").setMessage("Para instalar o APK verificado, permita instalações desta fonte (VR Lab) nas configurações do Android. Você poderá revogar essa permissão depois.").setNegativeButton("Cancelar",null).setPositiveButton("Abrir configurações",(x,y)->{try{a.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName())),INSTALL_PERMISSION);}catch(Exception e){message("Abra as configurações de instalação de apps desconhecidos manualmente.");}}).create();d.setOnDismissListener(x->promptOpen=false);d.show();return;}
        Uri uri=FileProvider.getUriForFile(a,a.getPackageName()+".updates",pending);Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(uri,"application/vnd.android.package-archive");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);i.setClipData(android.content.ClipData.newRawUri("APK",uri));a.startActivity(i);
    }catch(Exception e){message("Não foi possível abrir o instalador do Android.");}}
    void permissionReturned(){if(a.getPackageManager().canRequestPackageInstalls())install();else message("Instalação não autorizada. Você pode tentar novamente pelo menu.");}
}
