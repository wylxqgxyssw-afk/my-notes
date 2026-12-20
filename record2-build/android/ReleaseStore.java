package com.diyrecord.migrated;
import android.content.Context;
import android.webkit.WebResourceResponse;
import android.net.Uri;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.*;
public final class ReleaseStore {
 static final String PROJECT="xzrlqxrfkccswybiowhc", PREFIX="https://raw.githubusercontent.com/wylxqgxyssw-afk/my-notes/main/record2-release/";
 static final String API="https://api.github.com/repos/wylxqgxyssw-afk/my-notes/contents/record2-release/", PAGES="https://wylxqgxyssw-afk.github.io/my-notes/record2-release/";
 static final int MAX=20*1024*1024;
 final Context context; final File root; volatile File active; volatile JSONObject manifest; volatile String report="启动"; JSONObject remote; long checked; final Object activeLock=new Object();
 ReleaseStore(Context c)throws Exception{context=c;root=new File(c.getFilesDir(),"record2-releases");root.mkdirs();manifest=parse(read(c.getAssets().open("version.json")));validate(manifest);for(File f:root.listFiles()==null?new File[0]:root.listFiles()){if(!f.isDirectory()||!f.getName().matches("release-[0-9]+"))continue;try{JSONObject m=parse(read(new FileInputStream(new File(f,"version.json"))));validate(m);if(number(m)>number(manifest)){verifyDir(f,m);active=f;manifest=m;}}catch(Exception e){note("启动回退 "+f.getName()+" "+e.getMessage());}}try{File cache=new File(root,"remote-version.json");JSONObject m=parse(read(new FileInputStream(cache)));validate(m);if(number(m)>number(manifest))remote=m;}catch(Exception ignored){}note("已加载 "+manifest.optString("display_version")+"，保留原登录与存储；原生网络修复24");}
 static byte[] read(InputStream stream)throws IOException{try(InputStream in=stream;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[16384];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>MAX)throw new IOException("文件超过大小限制");}return out.toByteArray();}}
 static JSONObject parse(byte[] bytes)throws JSONException{return new JSONObject(new String(bytes,StandardCharsets.UTF_8));}
 static int number(JSONObject m)throws Exception{String s=m.getString("version");if(!s.matches("1\\.0\\.[0-9]{3,9}"))throw new IOException("无效版本");return Integer.parseInt(s.substring(4));}
 static boolean safe(String n){return n.matches("(?:[A-Za-z0-9_-][A-Za-z0-9_.-]*/)*[A-Za-z0-9_-][A-Za-z0-9_.-]*\\.(?:html|json|webmanifest|js|css|png|svg|ico|woff2?|ttf)")&&!n.startsWith("client/");}
 static void validate(JSONObject m)throws Exception{int v=number(m);if(v<174||!PROJECT.equals(m.getString("projectRef"))||!"main".equals(m.getString("branch"))||!m.getString("display_version").equals("1.0.0."+(v-163))||!"git-blob-sha1".equals(m.getString("hashAlgorithm")))throw new IOException("发布清单项目、版本或分支不匹配");JSONObject f=m.getJSONObject("files");if(f.length()>160||!f.has("index.html")||!f.has("manifest.webmanifest"))throw new IOException("发布清单缺少文件");Iterator<String> it=f.keys();while(it.hasNext()){String n=it.next();if(!safe(n)||n.equals("version.json")||!f.getString(n).matches("[a-f0-9]{40}"))throw new IOException("无效资源 "+n);}}
 static void verify(byte[] b,String n,JSONObject m)throws Exception{MessageDigest d=MessageDigest.getInstance("SHA-1");d.update(("blob "+b.length+"\0").getBytes(StandardCharsets.UTF_8));byte[] x=d.digest(b);StringBuilder h=new StringBuilder();for(byte a:x)h.append(String.format(Locale.ROOT,"%02x",a&255));if(!h.toString().equals(m.getJSONObject("files").getString(n)))throw new IOException("哈希不匹配 "+n);if(n.equals("index.html")){String s=new String(b,StandardCharsets.UTF_8);if(!s.contains("content=\""+m.getString("version")+"\"")||!s.contains("https://"+PROJECT+".supabase.co"))throw new IOException("网页版本或项目不匹配");}}
 void verifyDir(File dir,JSONObject m)throws Exception{Iterator<String> it=m.getJSONObject("files").keys();while(it.hasNext()){String n=it.next();verify(read(new FileInputStream(new File(dir,n))),n,m);}}
 static void write(File f,byte[] b)throws IOException{File parent=f.getParentFile();if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException("创建目录失败");try(FileOutputStream o=new FileOutputStream(f)){o.write(b);o.getFD().sync();}}
 static void delete(File f){File[] a=f.listFiles();if(a!=null)for(File c:a)delete(c);f.delete();}
 void note(String s){report=new Date()+" "+s;try(FileOutputStream o=new FileOutputStream(new File(root,"update.log"),true)){o.write((report+"\n").getBytes(StandardCharsets.UTF_8));}catch(Exception ignored){}}
 // Standard TLS and system network routing remain intact. No trust-manager bypass.
 static HttpURLConnection connection(String url,int readTimeout)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
  c.setConnectTimeout(8000);c.setReadTimeout(readTimeout);c.setUseCaches(false);
  c.setRequestProperty("User-Agent","Record2/1.0.0.24");
  c.setRequestProperty("Accept","application/vnd.github.raw+json");
  c.setRequestProperty("Accept-Encoding","identity");
  return c;
 }
 byte[] getUrl(String url)throws Exception{
  HttpURLConnection c=connection(url,20000);
  try{int status=c.getResponseCode();if(status!=200)throw new IOException("HTTP "+status);return read(c.getInputStream());}
  finally{c.disconnect();}
 }
 String[] urls(String n){long t=System.currentTimeMillis()/15000;return new String[]{PREFIX+n+"?t="+t,PAGES+n+"?t="+t,API+n+"?ref=main"};}
 // The partial file is NEVER active. Whole-file SHA is checked by the caller before commit.
 // If a server ignores Range, discard the old partial and use the complete 200 response.
 static void transfer(String url,File part,int max)throws Exception{
  File parent=part.getParentFile();if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException("创建暂存目录失败");
  long start=part.isFile()?part.length():0;if(start>=max){if(!part.delete())throw new IOException("清理无效暂存失败");start=0;}
  HttpURLConnection c=connection(url,30000);
  c.setRequestProperty("Connection","close");
  if(start>0)c.setRequestProperty("Range","bytes="+start+"-");
  try{
   int status=c.getResponseCode();long expected=-1,whole=-1;
   if(status==206){
    String range=c.getHeaderField("Content-Range");
    Matcher r=Pattern.compile("bytes ([0-9]+)-([0-9]+)/([0-9]+)").matcher(range==null?"":range);
    if(!r.matches())throw new IOException("无效 Content-Range");
    long first=Long.parseLong(r.group(1)),last=Long.parseLong(r.group(2));whole=Long.parseLong(r.group(3));
    if(first!=start||last<first||whole<=last||whole>max)throw new IOException("分段范围不匹配");
    expected=last-first+1;
   }else if(status==200){
    start=0;expected=c.getContentLength();whole=expected;
    if(expected>max)throw new IOException("文件体积超限");
   }else if(status==416){if(part.exists()&&!part.delete())throw new IOException("清理无效分段失败");throw new IOException("HTTP 416；下次完整下载");}
   else throw new IOException("HTTP "+status);
   if(c.getContentLength()>=0&&expected>=0&&c.getContentLength()!=expected)throw new IOException("响应长度不匹配");
   long received=0;
   try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(part,start>0)){
    byte[] buf=new byte[16384];int n;
    while((n=in.read(buf))!=-1){
     received+=n;if(start+received>max||(expected>=0&&received>expected))throw new IOException("下载体积超限");
     out.write(buf,0,n);
    }
    out.getFD().sync();
   }
   if(expected>=0&&received!=expected)throw new IOException("下载中断 "+received+"/"+expected);
   if(whole>=0&&part.length()!=whole)throw new IOException("已续传 "+part.length()+"/"+whole);
  }finally{c.disconnect();}
 }
 byte[] existing(String n,JSONObject m){
  try{
   File a=active;byte[] b=a==null?read(context.getAssets().open(n)):read(new FileInputStream(new File(a,n)));
   verify(b,n,m);return b;
  }catch(Exception ignored){return null;}
 }
 byte[] download(String n,JSONObject m,File part)throws Exception{
  if(!safe(n))throw new IOException("不允许的路径");
  String detail="";
  for(int round=0;round<2;round++){
   for(String u:urls(n)){
    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("下载已中断");
    String host=new URL(u).getHost();long offset=part.isFile()?part.length():0;
    try{
     // A full partial may have survived interruption after the last byte.
     if(offset>0)try{byte[] b=read(new FileInputStream(part));verify(b,n,m);return b;}catch(Exception ignored){}
     note("下载 "+n+" / "+host+" / 第"+(round+1)+"轮 / 已有 "+offset+" 字节");
     transfer(u,part,MAX);
     byte[] b=read(new FileInputStream(part));
     try{verify(b,n,m);return b;}catch(Exception invalid){if(!part.delete())throw new IOException("清理校验失败分段失败");throw invalid;}
    }catch(Exception e){detail+=host+" "+e.getClass().getSimpleName()+": "+e.getMessage()+"; ";note("通道失败 "+n+" / "+host+" / 保留 "+(part.isFile()?part.length():0)+" 字节 / "+e.getClass().getSimpleName());}
   }
   if(round==0)Thread.sleep(800);
  }
  throw new IOException(n+" "+detail);
 }
 void cacheRemote(JSONObject m){
  try{File next=new File(root,"remote-version.next");write(next,m.toString().getBytes(StandardCharsets.UTF_8));if(!next.renameTo(new File(root,"remote-version.json")))next.delete();}catch(Exception ignored){}
 }
 synchronized JSONObject check()throws Exception{
  long now=System.currentTimeMillis();
  if(remote!=null&&now-checked<10000)return remote;
  note("检查 main/record2-release/version.json");JSONObject best=null;String detail="";
  // A valid newer manifest is sufficient. Avoid waiting for broken additional mirrors.
  for(String u:urls("version.json")){
   try{JSONObject m=parse(getUrl(u));validate(m);if(best==null||number(m)>number(best))best=m;if(number(m)>number(manifest))break;}
   catch(Exception e){detail+=new URL(u).getHost()+": "+e.getClass().getSimpleName()+" "+e.getMessage()+"; ";}
  }
  if(best==null){
   if(remote!=null&&number(remote)>=number(manifest)){checked=now;note("网络暂不可用；使用上次已验证清单 "+remote.getString("display_version")+" / "+detail);return remote;}
   throw new IOException("version.json "+detail);
  }
  if(remote!=null&&number(remote)>number(best))best=remote;
  remote=number(best)>=number(manifest)?best:manifest;checked=now;cacheRemote(remote);
  note("线上或已验证缓存 "+remote.getString("display_version")+" / 当前 "+manifest.getString("display_version")+(detail.isEmpty()?"":" / 备用通道 "+detail));return remote;
 }
 synchronized void update(String version)throws Exception{
  if(version.equals(manifest.getString("version")))return;
  JSONObject m=(remote!=null&&version.equals(remote.getString("version")))?remote:check();
  if(!version.equals(m.getString("version"))||number(m)<=number(manifest))throw new IOException("版本已变化或拒绝降级");
  // Stage is stable across process restarts and mirror failures; never erase a verified download on interruption.
  String suffix=m.getJSONObject("files").getString("index.html").substring(0,12);
  File stage=new File(root,"pending-"+number(m)+"-"+suffix),partials=new File(root,"parts-"+number(m)+"-"+suffix),dest=new File(root,"release-"+number(m));
  if(!stage.isDirectory()&&!stage.mkdirs())throw new IOException("创建暂存版本失败");
  long total=0;JSONObject files=m.getJSONObject("files");Iterator<String> it=files.keys();
  try{
   while(it.hasNext()){
    String n=it.next();File completed=new File(stage,n),part=new File(partials,n+".part");byte[] b=null;
    if(completed.isFile())try{b=read(new FileInputStream(completed));verify(b,n,m);note("复用已校验暂存 "+n);}catch(Exception ignored){b=null;}
    if(b==null){b=existing(n,m);if(b!=null)note("复用本机相同哈希 "+n);}
    if(b==null)b=download(n,m,part);
    verify(b,n,m);total+=b.length;if(total>80L*1024*1024)throw new IOException("发布体积超过限制");
    write(completed,b);if(part.exists())part.delete();
   }
   write(new File(stage,"version.json"),m.toString().getBytes(StandardCharsets.UTF_8));verifyDir(stage,m);
   if(dest.exists()){
    boolean valid=true;try{verifyDir(dest,m);}catch(Exception e){valid=false;}
    if(valid)delete(stage);
    else{if(!dest.renameTo(new File(root,"invalid-"+number(m)+"-"+System.nanoTime())))throw new IOException("旧损坏版本隔离失败");if(!stage.renameTo(dest))throw new IOException("版本目录提交失败");}
   }else if(!stage.renameTo(dest))throw new IOException("版本目录提交失败");
   synchronized(activeLock){active=dest;manifest=m;}
   if(partials.exists())delete(partials);
   note("更新成功 "+m.getString("display_version")+"；网页资源全部验证");
  }catch(Exception e){note("更新未完成；旧版本保留，暂存资源留待下次 "+e.getClass().getSimpleName()+": "+e.getMessage());throw e;}
 }
 WebResourceResponse reply(int code,String type,byte[] data){Map<String,String> hdr=new HashMap<>();hdr.put("Cache-Control","no-store");hdr.put("X-Content-Type-Options","nosniff");return new WebResourceResponse(type,"UTF-8",code,code==200?"OK":code==404?"Not Found":"Unavailable",hdr,new ByteArrayInputStream(data));}
 WebResourceResponse respond(Uri u){String n=u.getPath();n=n==null||n.equals("/")?"index.html":n.substring(1);try{if(n.equals("update-report.json")){String text=report;try{File f=new File(root,"update.log");try(RandomAccessFile z=new RandomAccessFile(f,"r")){long pos=Math.max(0,z.length()-6000);z.seek(pos);byte[] b=new byte[(int)(z.length()-pos)];z.readFully(b);text=new String(b,StandardCharsets.UTF_8);}}catch(Exception ignored){}return reply(200,"text/plain",text.getBytes(StandardCharsets.UTF_8));}if(n.equals("version.json")){JSONObject m=u.getQueryParameter("check")!=null?check():manifest;return reply(200,"application/json",m.toString().getBytes(StandardCharsets.UTF_8));}if(!safe(n))return reply(404,"text/plain",new byte[0]);if(n.equals("index.html")&&u.getQueryParameter("update")!=null&&u.getQueryParameter("v")!=null)update(u.getQueryParameter("v"));File a;JSONObject current;synchronized(activeLock){a=active;current=manifest;}if(!current.getJSONObject("files").has(n))return reply(404,"text/plain",new byte[0]);byte[] b=a==null?read(context.getAssets().open(n)):read(new FileInputStream(new File(a,n)));String type=n.endsWith(".html")?"text/html":n.endsWith(".js")?"application/javascript":n.endsWith(".css")?"text/css":n.endsWith(".png")?"image/png":n.endsWith(".svg")?"image/svg+xml":n.endsWith(".webmanifest")?"application/manifest+json":"application/octet-stream";return reply(200,type,b);}catch(Exception e){note("失败 "+n+": "+e.getClass().getSimpleName()+" "+e.getMessage());return reply(503,"text/plain",report.getBytes(StandardCharsets.UTF_8));}}
}
