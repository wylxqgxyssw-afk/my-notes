using System;
using System.Drawing;
using System.Windows.Forms;
using System.Diagnostics;
using System.IO;
using System.Net;
using System.Threading.Tasks;
using System.Reflection;
using System.Runtime.InteropServices;
using Microsoft.Win32;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;
[assembly: AssemblyTitle("有点空・录")]
[assembly: AssemblyProduct("有点空・录")]
[assembly: AssemblyFileVersion("1.0.0.17")]
[assembly: AssemblyVersion("1.0.0.17")]
internal static class Program {
 [STAThread] static void Main(string[] args) {
  Application.EnableVisualStyles(); Application.SetCompatibleTextRenderingDefault(false);
  if(args.Length==1 && args[0]=="--probe") { try { File.WriteAllText(Path.Combine(AppDomain.CurrentDomain.BaseDirectory,"runtime-probe.txt"),CoreWebView2Environment.GetAvailableBrowserVersionString(null)); Environment.ExitCode=0; } catch(Exception e) { File.WriteAllText(Path.Combine(AppDomain.CurrentDomain.BaseDirectory,"runtime-probe.txt"),e.ToString()); Environment.ExitCode=1; } return; }
  Application.Run(new MainWindow());
 }
}
internal sealed class MainWindow:Form {
 readonly string appDir=AppDomain.CurrentDomain.BaseDirectory;
 readonly string root=Path.GetFullPath(Path.Combine(AppDomain.CurrentDomain.BaseDirectory,".."));
 readonly Label status=new Label(); WebView2 web; Uri baseUri; string expectedRef;

 [DllImport("dwmapi.dll")] static extern int DwmSetWindowAttribute(IntPtr hwnd,int attribute,ref int value,int size);
 [DllImport("dwmapi.dll")] static extern int DwmGetWindowAttribute(IntPtr hwnd,int attribute,out int value,int size);
 int lastTheme=-1; bool applyingTheme=false;
 static int SystemDark(){
  if(SystemInformation.HighContrast)return 0;
  using(var key=Registry.CurrentUser.OpenSubKey(@"Software\Microsoft\Windows\CurrentVersion\Themes\Personalize")){
   return key!=null && Convert.ToInt32(key.GetValue("AppsUseLightTheme",1))==0?1:0;
  }
 }
 void ApplySystemTheme(bool force){
  if(!IsHandleCreated||IsDisposed||applyingTheme)return;
  applyingTheme=true;
  try{
   int dark=SystemDark(); if(!force&&lastTheme==dark)return;
   int attr=20,hr=DwmSetWindowAttribute(Handle,attr,ref dark,4);
   if(hr!=0){attr=19;hr=DwmSetWindowAttribute(Handle,attr,ref dark,4);}
   int actual=-1,readHr=hr==0?DwmGetWindowAttribute(Handle,attr,out actual,4):hr;
   BackColor=SystemInformation.HighContrast?SystemColors.Window:(dark==1?Color.FromArgb(32,32,32):Color.White);
   status.BackColor=BackColor;
   status.ForeColor=SystemInformation.HighContrast?SystemColors.WindowText:(dark==1?Color.White:Color.Black);
   lastTheme=dark;
   LaunchReport("THEME "+DateTime.Now.ToString("s")+" requested="+dark+" attribute="+attr+" setHRESULT="+hr+" getHRESULT="+readHr+" actual="+actual+" highContrast="+SystemInformation.HighContrast);
  }catch(Exception e){LaunchReport("THEME ERROR "+e.GetType().Name+": "+e.Message);}
  finally{applyingTheme=false;}
 }
 protected override void OnHandleCreated(EventArgs e){base.OnHandleCreated(e);ApplySystemTheme(true);}
 protected override void WndProc(ref Message m){
  base.WndProc(ref m);
  if(m.Msg==0x001A||m.Msg==0x031A||m.Msg==0x0320)ApplySystemTheme(true);
 }
 string brandIconPath=""; void RefreshBrand(){try{string name=File.ReadAllText(Path.Combine(appDir,"brand-name.txt")).Trim();if(name.Length>0)Text=name;string icon=File.ReadAllText(Path.Combine(appDir,"brand-icon-path.txt")).Trim();if(icon!=brandIconPath && File.Exists(icon)){using(var image=new Icon(icon)){Icon=(Icon)image.Clone();}brandIconPath=icon;}}catch{}}
 public MainWindow(){ Text="有点空・录"; Width=1150; Height=800; MinimumSize=new Size(430,520); StartPosition=FormStartPosition.CenterScreen; ShowInTaskbar=true; ShowIcon=true; Icon=System.Drawing.Icon.ExtractAssociatedIcon(Application.ExecutablePath); status.Dock=DockStyle.Fill; status.TextAlign=ContentAlignment.MiddleCenter; status.Text="正在启动记录2…"; status.BackColor=Color.White; status.ForeColor=Color.Black; Controls.Add(status); var timer=new System.Windows.Forms.Timer();timer.Interval=3000;timer.Tick+=(a,b)=>{RefreshBrand();ApplySystemTheme(false);};timer.Start();RefreshBrand();FormClosed+=(a,b)=>timer.Dispose();Shown+=async delegate { ApplySystemTheme(true); KickUpdater(); await StartApp(); }; FormClosed+=(a,b)=>KickUpdater(); }
 void KickUpdater(){try {string node=File.ReadAllText(Path.Combine(appDir,"node-path.txt")).Trim(); string script=Path.Combine(appDir,"record-updater.js"); if(!File.Exists(node)||!File.Exists(script))return; var si=new ProcessStartInfo(node,"\""+script+"\"");si.UseShellExecute=false;si.CreateNoWindow=true;si.WorkingDirectory=appDir;Process.Start(si);}catch(Exception e){LaunchReport("Updater start: "+e.Message);}}
 bool LocalUrl(string s){Uri u;return Uri.TryCreate(s,UriKind.Absolute,out u)&&u.Scheme=="http"&&u.Host==baseUri.Host&&u.Port==baseUri.Port;}
 void LaunchReport(string message){try{File.AppendAllText(Path.Combine(root,"Record2-window.log"),Environment.NewLine+"WINDOW: "+message+Environment.NewLine);}catch{}}
 void External(string s){Uri u;if(Uri.TryCreate(s,UriKind.Absolute,out u)&&(u.Scheme=="https"||u.Scheme=="http")){try{Process.Start(new ProcessStartInfo(s){UseShellExecute=true});}catch{}}}
 async Task<string> Check(){try{var req=(HttpWebRequest)WebRequest.Create(baseUri);req.Proxy=null;req.AllowAutoRedirect=false;var task=req.GetResponseAsync();if(await Task.WhenAny(task,Task.Delay(2500))!=task){req.Abort();return "offline";}using(var res=(HttpWebResponse)await task){if(res.StatusCode!=HttpStatusCode.OK)return "wrong";using(var sr=new StreamReader(res.GetResponseStream())){string h=await sr.ReadToEndAsync();var match=System.Text.RegularExpressions.Regex.Match(h,@"\bCLOUD_PROJECT_URL\s*=\s*['""]https://([a-z0-9-]+)\.supabase\.co/?['""]",System.Text.RegularExpressions.RegexOptions.IgnoreCase);return match.Success&&match.Groups[1].Value==expectedRef?"ready":"wrong";}}}catch(WebException e){if(e.Response!=null){e.Response.Dispose();return "wrong";}return "offline";}catch{return "offline";}}
 async Task StartApp(){try{
  string url=File.ReadAllText(Path.Combine(appDir,"record-url.txt")).Trim(); expectedRef=File.ReadAllText(Path.Combine(appDir,"record-ref.txt")).Trim();
  if(!Uri.TryCreate(url,UriKind.Absolute,out baseUri)||baseUri.Scheme!="http"||(baseUri.Host!="localhost"&&baseUri.Host!="127.0.0.1"))throw new Exception("记录2地址未确认。");
  string state=await Check(); if(state=="wrong")throw new Exception("本地端口返回其他项目，已停止，避免连接记录1。");
  if(state!="ready"){
   string nodeFile=Path.Combine(appDir,"node-path.txt");
   if(!File.Exists(nodeFile))throw new Exception("原记录2网页服务当前未启动。请先启动原服务，或使用完整源文件重新安装。");
   string node=File.ReadAllText(nodeFile).Trim(), server=Path.Combine(appDir,"record-server.js"), config=Path.Combine(appDir,"record-source.json");
   if(!File.Exists(node)||!File.Exists(server)||!File.Exists(config))throw new Exception("记录2本地服务文件缺失。");
   var si=new ProcessStartInfo(node,"\""+server+"\" \""+config+"\"");si.UseShellExecute=false;si.CreateNoWindow=true;si.WorkingDirectory=appDir;Process.Start(si);
   bool ok=false;for(int i=0;i<50;i++){await Task.Delay(400);state=await Check();if(state=="ready"){ok=true;break;}if(state=="wrong")throw new Exception("本地服务返回其他项目。");}if(!ok)throw new Exception("记录2本地服务未响应；源文件可能被移动或端口被占用。");
  }
  web=new WebView2();web.Dock=DockStyle.Fill;Controls.Add(web);web.BringToFront();var env=await CoreWebView2Environment.CreateAsync(null,Path.Combine(root,"native-profile"),null);await web.EnsureCoreWebView2Async(env);web.CoreWebView2.Settings.IsWebMessageEnabled=false;
  web.CoreWebView2.NavigationStarting+=(s,e)=>{if(!LocalUrl(e.Uri)){e.Cancel=true;External(e.Uri);}};
  web.CoreWebView2.NewWindowRequested+=(s,e)=>{e.Handled=true;if(LocalUrl(e.Uri))web.CoreWebView2.Navigate(e.Uri);else External(e.Uri);};
  web.CoreWebView2.NavigationCompleted+=(s,e)=>{if(!e.IsSuccess){status.Text="页面加载失败："+e.WebErrorStatus;status.BringToFront();LaunchReport("Navigation failed: "+e.WebErrorStatus);}else{status.Visible=false;LaunchReport("Navigation complete; login and taskbar require user acceptance.");}};web.CoreWebView2.Navigate(baseUri.AbsoluteUri);
 }catch(Exception e){status.Visible=true;status.Text="启动失败：\r\n"+e.Message;status.BringToFront();LaunchReport(e.Message);}}
}