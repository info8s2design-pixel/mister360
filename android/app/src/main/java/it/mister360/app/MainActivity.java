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
 web.loadUrl("https://app.mister360.local/index.html");}
 public class Bridge{
 @JavascriptInterface public void download(String name,String mime,String data){runOnUiThread(()->{try{pending=Base64.decode(data,Base64.DEFAULT);Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType(mime);i.putExtra(Intent.EXTRA_TITLE,name);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,12);}catch(Exception e){android.widget.Toast.makeText(MainActivity.this,"Esportazione non riuscita",0).show();}});}
 @JavascriptInterface public void print(){runOnUiThread(()->{android.print.PrintManager p=(android.print.PrintManager)getSystemService(PRINT_SERVICE);p.print("Mister 360",web.createPrintDocumentAdapter("Mister 360"),null);});}
 @JavascriptInterface public void share(String text){runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,text);startActivity(Intent.createChooser(i,"Condividi report"));});}
 }
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==11&&picker!=null){picker.onReceiveValue(c==RESULT_OK&&d!=null?new Uri[]{d.getData()}:null);picker=null;}if(r==12){if(c==RESULT_OK&&d!=null&&pending!=null)try(OutputStream o=getContentResolver().openOutputStream(d.getData())){o.write(pending);android.widget.Toast.makeText(this,"File salvato",0).show();}catch(Exception e){android.widget.Toast.makeText(this,"Salvataggio non riuscito",0).show();}pending=null;}}
}
