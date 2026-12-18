package de.balaz.klaber;

import android.app.Activity;
import android.graphics.Color;
import android.webkit.*;
import android.view.WindowInsets;
import org.json.JSONObject;
import java.util.Map;

/** An isolated, local-only WebView using the exact same assets as Firebase Hosting. */
final class KlaberPremiumView extends WebView {
 interface Actions {
  void send(String kind,int value);
  void restart();
  void leave();
  void react(int index);
  void speak(String words);
  void stopSpeech();
 }
 private final Activity activity;
 private final Actions actions;
 private String pending;
 private boolean ready,disposed,foreground=true;
 KlaberPremiumView(Activity a,Actions callbacks){
  super(a);activity=a;actions=callbacks;
  setBackgroundColor(Color.rgb(17,11,7));
  WebSettings s=getSettings();s.setJavaScriptEnabled(true);s.setMediaPlaybackRequiresUserGesture(false);
  s.setAllowFileAccess(true);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);s.setBlockNetworkLoads(true);
  setVerticalScrollBarEnabled(false);setHorizontalScrollBarEnabled(false);
  if(android.os.Build.VERSION.SDK_INT>=30)setOnApplyWindowInsetsListener((v,i)->{
   android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   v.setPadding(z.left,z.top,z.right,z.bottom);return i;
  });
  setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
   @Override public boolean shouldOverrideUrlLoading(WebView w,String url){return true;}
   @Override public void onPageFinished(WebView w,String url){
    if(!disposed&&url.equals("file:///android_asset/premium.html")){ready=true;
     eval("KlaberPremium.setVolume("+GameAudio.volume(activity,"music")+","+GameAudio.volume(activity,"sfx")+");");
     if(!foreground)eval("KlaberPremium.pause();");flush();}
   }
  });
  addJavascriptInterface(new Bridge(),"KlaberNative");
  loadUrl("file:///android_asset/premium.html");
 }
 void update(Map<String,Object> options){pending=new JSONObject(options).toString();flush();}
 private void eval(String js){if(ready&&!disposed)evaluateJavascript(js,null);}
 private void flush(){if(pending!=null)eval("KlaberPremiumNative.update("+pending+");");}
 void pauseGame(){foreground=false;eval("KlaberPremium.pause();");onPause();}
 void resumeGame(){foreground=true;onResume();eval("KlaberPremium.resume();");}
 void dispose(){if(disposed)return;eval("KlaberPremium.pause();");disposed=true;removeJavascriptInterface("KlaberNative");stopLoading();if(getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)getParent()).removeView(this);destroy();}
 private void run(Runnable r){activity.runOnUiThread(()->{if(!disposed)r.run();});}
 private final class Bridge {
  @JavascriptInterface public void send(String kind,int value){if(kind!=null&&kind.matches("[BDEKP]")&&value>=0&&value<=31)run(()->actions.send(kind,value));}
  @JavascriptInterface public void restart(){run(actions::restart);}
  @JavascriptInterface public void leave(){run(actions::leave);}
  @JavascriptInterface public void react(int i){if(i>=0&&i<9)run(()->actions.react(i));}
  @JavascriptInterface public void speak(String words){if(words!=null&&words.length()<=100)run(()->actions.speak(words));}
  @JavascriptInterface public void stopSpeech(){run(actions::stopSpeech);}
  @JavascriptInterface public void volume(float m,float s){if(Float.isFinite(m)&&Float.isFinite(s))run(()->GameAudio.prefs(activity).edit().putFloat("music",Math.max(0,Math.min(1,m))).putFloat("sfx",Math.max(0,Math.min(1,s))).apply());}
 }
}
