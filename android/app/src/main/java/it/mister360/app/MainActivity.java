package it.mister360.app;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.content.*;
import android.net.Uri;
import android.view.View;
import android.util.Base64;
import java.io.*;
public class MainActivity extends Activity {
 WebView web; ValueCallback<Uri[]> picker; byte[] pending;
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(0xff011f41);getWindow().setNavigationBarColor(0xff011f41);android.widget.FrameLayout root=new android.widget.FrameLayout(this);root.setBackgroundColor(0xff011f41);web=new WebView(this);root.addView(web,new android.widget.FrameLayout.LayoutParams(-1,-1));setContentView(root);root.setOnApplyWindowInsetsListener((v,i)->{if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets bars=i.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout()|android.view.WindowInsets.Type.ime());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);}else{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());}return i;});root.requestApplyInsets();
 WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);
 web.addJavascriptInterface(new Bridge(),"AndroidM360");
 web.setWebViewClient(new WebViewClient(){
 @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest q){Uri u=q.getUrl();if(!"https".equals(u.getScheme())||!"app.mister360.local".equals(u.getHost()))return new WebResourceResponse("text/plain","UTF-8",403,"Forbidden",java.util.Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));String p=u.getPath();if(p==null||p.equals("/"))p="/index.html";try{String mime=p.endsWith(".js")?"application/javascript":p.endsWith(".svg")?"image/svg+xml":p.endsWith(".json")?"application/json":p.endsWith(".pdf")?"application/pdf":"text/html";return new WebResourceResponse(mime,p.endsWith(".pdf")?null:"UTF-8",getAssets().open("web"+p));}catch(Exception e){return new WebResourceResponse("text/plain","UTF-8",404,"Not Found",java.util.Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}}
 @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest q){Uri u=q.getUrl();if("https".equals(u.getScheme())&&"app.mister360.local".equals(u.getHost()))return false;if("https".equals(u.getScheme()))try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception ignored){}return true;}
 });
 web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams p){if(picker!=null)picker.onReceiveValue(null);picker=cb;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("application/json");i.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,11);return true;}catch(Exception e){picker=null;return false;}}});
 web.loadUrl("https://app.mister360.local/index.html");checkUpdate(false);}
 public class Bridge{
 @JavascriptInterface public void checkUpdates(){runOnUiThread(()->checkUpdate(true));}
 @JavascriptInterface public void download(String name,String mime,String data){runOnUiThread(()->{try{pending=Base64.decode(data,Base64.DEFAULT);Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType(mime);i.putExtra(Intent.EXTRA_TITLE,name);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,12);}catch(Exception e){android.widget.Toast.makeText(MainActivity.this,"Esportazione non riuscita",0).show();}});}
 @JavascriptInterface public void print(){runOnUiThread(()->{android.print.PrintManager p=(android.print.PrintManager)getSystemService(PRINT_SERVICE);p.print("Mister 360",web.createPrintDocumentAdapter("Mister 360"),null);});}
 @JavascriptInterface public void share(String text){runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,text);startActivity(Intent.createChooser(i,"Condividi report"));});}
 }
 private static final String RELEASE="https://github.com/info8s2design-pixel/mister360/releases/download/v1.0.4/";
 private boolean checking=false, downloading=false;
 private void notice(String t){android.widget.Toast.makeText(this,t,android.widget.Toast.LENGTH_LONG).show();}
 private void checkUpdate(boolean manual){
 if(checking||downloading)return;checking=true;
 new Thread(()->{try{
 java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL(RELEASE+"update.json?ts="+System.currentTimeMillis()).openConnection();c.setConnectTimeout(8000);c.setReadTimeout(8000);
 org.json.JSONObject j;try(InputStream in=c.getInputStream()){ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){o.write(b,0,n);if(o.size()>16384)throw new IOException();}j=new org.json.JSONObject(o.toString("UTF-8"));}finally{c.disconnect();}
 int code=j.getInt("versionCode");String hash=j.getString("sha256");String version=j.optString("versionName","1.0.4");if(!hash.matches("[a-f0-9]{64}"))throw new IOException();
 int installed=getPackageManager().getPackageInfo(getPackageName(),0).versionCode;
 runOnUiThread(()->{checking=false;if(isFinishing()||isDestroyed())return;if(code<=installed){if(manual)notice("Mister 360 è aggiornato.");return;}if(!manual&&getPreferences(0).getInt("dismissedUpdate",0)==code)return;
 new android.app.AlertDialog.Builder(this).setTitle("Aggiornamento disponibile").setMessage("Mister 360 "+version+" · build "+code+"\nPrima di aggiornare, esporta un backup JSON. Android chiederà conferma.").setPositiveButton("Aggiorna ora",(d,w)->downloadUpdate(hash,code)).setNegativeButton("Più tardi",(d,w)->getPreferences(0).edit().putInt("dismissedUpdate",code).apply()).show();});
 }catch(Exception e){runOnUiThread(()->{checking=false;if(manual)notice("Verifica non disponibile. Riprova con Internet.");});}}).start();}
 private void downloadUpdate(String hash,int code){
 if(downloading)return;
 if(android.os.Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){new android.app.AlertDialog.Builder(this).setTitle("Autorizzazione Android").setMessage("Consenti a Mister 360 di installare aggiornamenti, poi torna in Impostazioni e premi Verifica aggiornamenti.").setPositiveButton("Apri impostazioni",(d,w)->startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())))).setNegativeButton("Annulla",null).show();return;}
 try{android.app.DownloadManager dm=(android.app.DownloadManager)getSystemService(DOWNLOAD_SERVICE);
 android.app.DownloadManager.Request req=new android.app.DownloadManager.Request(Uri.parse(RELEASE+"Mister360-1.0.4.apk")).setTitle("Mister 360 – aggiornamento").setMimeType("application/vnd.android.package-archive").setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED).setDestinationInExternalFilesDir(this,android.os.Environment.DIRECTORY_DOWNLOADS,"Mister360-"+code+"-"+System.currentTimeMillis()+".apk");
 long id=dm.enqueue(req);downloading=true;notice("Download aggiornamento avviato.");
 new Thread(()->{try{for(int i=0;i<300;i++){Thread.sleep(1000);int status;try(android.database.Cursor cur=dm.query(new android.app.DownloadManager.Query().setFilterById(id))){if(cur==null||!cur.moveToFirst())throw new IOException();status=cur.getInt(cur.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_STATUS));}
 if(status==android.app.DownloadManager.STATUS_FAILED)throw new IOException();
 if(status==android.app.DownloadManager.STATUS_SUCCESSFUL){Uri uri=dm.getUriForDownloadedFile(id);java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-256");try(InputStream in=getContentResolver().openInputStream(uri)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)md.update(b,0,n);}StringBuilder hex=new StringBuilder();for(byte b:md.digest())hex.append(String.format(java.util.Locale.US,"%02x",b&255));if(!hash.equals(hex.toString())){dm.remove(id);throw new IOException();}
 runOnUiThread(()->{downloading=false;try{Intent install=new Intent(Intent.ACTION_VIEW);install.setDataAndType(uri,"application/vnd.android.package-archive");install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(install);}catch(Exception e){notice("Apri il download dalla notifica Android per installarlo.");}});return;}}
 throw new IOException();}catch(Exception e){runOnUiThread(()->{downloading=false;notice("Aggiornamento non completato. Riprova.");});}}).start();
 }catch(Exception e){downloading=false;notice("Impossibile avviare il download.");}}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==11&&picker!=null){picker.onReceiveValue(c==RESULT_OK&&d!=null?new Uri[]{d.getData()}:null);picker=null;}if(r==12){if(c==RESULT_OK&&d!=null&&pending!=null)try(OutputStream o=getContentResolver().openOutputStream(d.getData())){o.write(pending);android.widget.Toast.makeText(this,"File salvato",0).show();}catch(Exception e){android.widget.Toast.makeText(this,"Salvataggio non riuscito",0).show();}pending=null;}}
}
