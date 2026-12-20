package com.diyrecord.migrated;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.Cipher;
import javax.crypto.spec.*;
public final class NativeUpdates {
 static final String PROJECT="xzrlqxrfkccswybiowhc",PKG="com.diyrecord.migrated",CERT="e25c52dd91947413e43375498b901a20365150a5b3f2920fd4f8d2c23d7bb9ed";
 static final String RAW="https://raw.githubusercontent.com/wylxqgxyssw-afk/my-notes/main/",API="https://api.github.com/repos/wylxqgxyssw-afk/my-notes/contents/",PAGES="https://wylxqgxyssw-afk.github.io/my-notes/";
 final Activity activity; final File dir; final ExecutorService executor=Executors.newSingleThreadExecutor(); final Handler handler=new Handler(Looper.getMainLooper()); final ReleaseStore releases;
 volatile boolean foreground=false,busy=false,closed=false; long prompted=0; volatile int pendingCode=0; final Runnable tick=new Runnable(){public void run(){if(closed)return;if(foreground)check();handler.postDelayed(this,60000);}};
 NativeUpdates(Activity a,ReleaseStore r){activity=a;releases=r;dir=new File(a.getFilesDir(),"record2-native");dir.mkdirs();handler.postDelayed(tick,5000);}
 void resume(){foreground=true;if(pendingCode>0)offer();else check();}
 void pause(){foreground=false;}
 void destroy(){closed=true;handler.removeCallbacks(tick);executor.shutdownNow();}
 void log(String s){releases.note("原生APK "+s);}
 static byte[] read(InputStream in,int limit)throws Exception{try(InputStream x=in;ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] b=new byte[16384];int n;while((n=x.read(b))!=-1){o.write(b,0,n);if(o.size()>limit)throw new IOException("体积超限");}return o.toByteArray();}}
 static String hash(byte[] b)throws Exception{byte[] a=MessageDigest.getInstance("SHA-256").digest(b);StringBuilder s=new StringBuilder();for(byte x:a)s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
 static int code(PackageInfo p){return Build.VERSION.SDK_INT>=28?(int)p.getLongVersionCode():p.versionCode;}
 static String[] urls(String path){long t=System.currentTimeMillis()/30000;return new String[]{RAW+path+"?t="+t,PAGES+path+"?t="+t,API+path+"?ref=main"};}
 static byte[] fetch(String path,int max)throws Exception{
  String detail="";
  for(int round=0;round<2;round++){
   int missing=0;
   for(String url:urls(path)){
    HttpURLConnection c=null;
    try{
     c=ReleaseStore.connection(url,25000);int status=c.getResponseCode();
     if(status==404&&path.endsWith("android-update.json")){missing++;continue;}
     if(status!=200)throw new IOException("HTTP "+status);
     return read(c.getInputStream(),max);
    }catch(Exception e){detail+=new URL(url).getHost()+" "+e.getClass().getSimpleName()+": "+e.getMessage()+"; ";}
    finally{if(c!=null)c.disconnect();}
   }
   if(missing==3)return null;
   if(round==0)Thread.sleep(800);
  }
  throw new IOException(path+" "+detail);
 }
 byte[] encrypted(JSONObject m,int v)throws Exception{
  String expected=m.getString("encryptedSha256");if(!expected.matches("[a-f0-9]{64}"))throw new IOException("密文SHA无效");
  File part=new File(dir,"encrypted-"+v+"-"+expected.substring(0,12)+".part");String detail="";
  for(int round=0;round<2;round++)for(String url:urls("record2-native/record2-update.enc")){
   if(closed||Thread.currentThread().isInterrupted())throw new InterruptedIOException("原生下载暂停");
   try{
    if(part.isFile())try{byte[] cached=read(new FileInputStream(part),60*1024*1024);if(hash(cached).equals(expected))return cached;}catch(Exception ignored){}
    log("下载 "+v+" / "+new URL(url).getHost()+" / 暂存 "+part.length()+" 字节");
    ReleaseStore.transfer(url,part,60*1024*1024);byte[] bytes=read(new FileInputStream(part),60*1024*1024);
    if(!hash(bytes).equals(expected)){if(!part.delete())throw new IOException("无法清除校验失败密文");throw new IOException("密文哈希失败");}
    return bytes;
   }catch(Exception e){detail+=new URL(url).getHost()+": "+e.getClass().getSimpleName()+" "+e.getMessage()+"; ";}
  }
  throw new IOException("原生下载未完成，保留分段 "+detail);
 }
 boolean verified(File apk,int expected)throws Exception{PackageManager pm=activity.getPackageManager();PackageInfo info=pm.getPackageArchiveInfo(apk.getAbsolutePath(),Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES);if(info==null||!PKG.equals(info.packageName)||code(info)!=expected)return false;Signature[] sig=Build.VERSION.SDK_INT>=28?info.signingInfo.getApkContentsSigners():info.signatures;return sig!=null&&sig.length==1&&CERT.equals(hash(sig[0].toByteArray()));}
 synchronized void check(){if(busy||closed)return;busy=true;executor.execute(()->{try{if(!foreground)return;byte[] raw=fetch("record2-native/android-update.json",65536);if(raw==null){log("个人原生发布通道暂无更新；网页更新独立");return;}JSONObject m=new JSONObject(new String(raw,StandardCharsets.UTF_8));int v=m.getInt("versionCode"),current=code(activity.getPackageManager().getPackageInfo(PKG,0));if(!PROJECT.equals(m.getString("projectRef"))||!PKG.equals(m.getString("package"))||!"record2-native/record2-update.enc".equals(m.getString("file")))throw new IOException("发布身份不匹配");if(v<=current){log("当前原生版本 "+current+"，没有新原生APK");return;}byte[] key=read(activity.getAssets().open("record2-update.key"),32);if(key.length!=32||!hash(key).substring(0,16).equals(m.getString("keyId")))throw new IOException("个人更新密钥不匹配，拒绝其他设备渠道");File apk=new File(dir,"pending.apk");if(apk.exists()&&hash(read(new FileInputStream(apk),60*1024*1024)).equals(m.getString("apkSha256"))&&verified(apk,v)){pendingCode=v;handler.post(()->offer());return;}log("下载原生版本 "+v);byte[] enc=encrypted(m,v);if(enc==null||enc.length<29||!hash(enc).equals(m.getString("encryptedSha256")))throw new IOException("密文哈希失败");Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,Arrays.copyOfRange(enc,0,12)));byte[] data=c.doFinal(enc,12,enc.length-12);if(!hash(data).equals(m.getString("apkSha256")))throw new IOException("APK哈希失败");File tmp=new File(dir,"pending-next.apk");try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data);out.getFD().sync();}if(!verified(tmp,v)){tmp.delete();throw new IOException("APK包名、版本或原签名验证失败");}if(apk.exists()&&!apk.delete())throw new IOException("无法替换旧待安装文件");if(!tmp.renameTo(apk))throw new IOException("待安装文件提交失败");new File(dir,"encrypted-"+v+"-"+m.getString("encryptedSha256").substring(0,12)+".part").delete();pendingCode=v;log("已校验原签名；等待安卓系统安装确认 "+v);handler.post(()->offer());}catch(Exception e){log("失败 "+e.getClass().getSimpleName()+": "+e.getMessage());}finally{busy=false;}});}
 void offer(){if(!foreground||closed||pendingCode<=0||System.currentTimeMillis()-prompted<300000)return;prompted=System.currentTimeMillis();new AlertDialog.Builder(activity).setTitle("有点空・录：原生更新").setMessage("已下载并验证同一签名的新原生版本。安卓系统需要确认覆盖安装，登录状态与历史数据保留。普通网页更新无需安装。").setNegativeButton("稍后",null).setPositiveButton("安装",(d,w)->install()).show();}
 void install(){try{if(Build.VERSION.SDK_INT>=26&&!activity.getPackageManager().canRequestPackageInstalls()){activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+PKG)));prompted=0;log("等待允许本应用安装更新");return;}File apk=new File(dir,"pending.apk");if(!verified(apk,pendingCode))throw new IOException("安装前签名复验失败");Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(Uri.parse("content://"+PKG+".updates/pending.apk"),"application/vnd.android.package-archive");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);activity.startActivity(i);log("已打开系统安装器");}catch(Exception e){log("安装器失败 "+e.getMessage());new AlertDialog.Builder(activity).setMessage("安装器失败："+e.getMessage()).setPositiveButton("关闭",null).show();}}
}
