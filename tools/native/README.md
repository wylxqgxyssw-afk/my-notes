# 安卓客户端更新桥接器

## 现有机制与路径
- 网页：index.html、version.json、service-worker.js、manifest.webmanifest。
- 当前已发布安卓客户端：client/DIYRecord.apk、client/version.json（本次归档时 versionCode 10 / versionName 2.10）。
- 包名：com.diyrecord.client。必须复用原本地签名，禁止生成新密钥覆盖正式签名。
- 仓库内桥接器：DIYRecord-NativeBridge-V11.cmd，含 V10 发布器兼容补丁及 V11 未签名测试包。首次安装在 Windows 上双击运行；要求 Node.js、原有 %LOCALAPPDATA%\DIYRecordPublisher\publisher-v9.cjs、已有签名环境及网络。原发布器仍在运行时，按桥接器提示先停止，避免并发发布。
- 桥接器将脚本写入本地 DIYRecordPublisher 目录并设置 Windows 登录启动项；电脑在线时轮询既有仓库。不会因每次网页提交而重新签名 APK。不要求重复输入 YES。

## 后续手机更新任务
1. 核对 main 最新提交和 client/version.json；从已验证的客户端构建基础修改指定原生资源，保留其余逻辑、包名和更新检查。生成更高 versionCode 的未签名 APK，检查清单、完整性、功能和构建来源。
2. 将审核后的 APK 放到 client/pending/DIYRecord-Client-V<versionCode>.unsigned.apk；同一提交中写入 client/pending.json。字段：
```json
{
  "package": "com.diyrecord.client",
  "versionCode": 12,
  "sha256": "<实际未签名 APK 的 64 位小写 SHA256>",
  "file": "pending/DIYRecord-Client-V12.unsigned.apk"
}
```
以上仅示例格式，不是有效的发布任务，不得照抄虚构哈希。当前未创建 pending.json，不触发额外发布。
3. 已启动的 V11 桥接器读取任务，核对包名、递增版本号、路径和 SHA256，使用原有本地签名发布流程。它也包含首次 V11 改名测试包，在远端版本低于 11 时尝试发布。
4. 发布后确认 client/DIYRecord.apk 的真实签名、版本及哈希与 client/version.json 对应；核实 GitHub Pages 部署，检查手机原软件是否弹窗、点击后系统覆盖安装、桌面名称和图标正确且登录/数据保留。
5. 只在真机确认后标记整个闭环完成。电脑离线、缺少签名环境、旧发布器锁定、网络或仓库推送冲突都可能阻止更新，不应宣称已安装。

## 安全及限制
仓库公开，禁止上传私钥、签名密码、GitHub 凭据或原始私有发布器配置。桥接器不应自动执行仓库中的脚本更新；本地安装的桥接器版本需要明确维护。公有仓库可读不等于可写；务必控制写权限并审查 APK 来源。当前桥接器的包名/哈希检查不是独立代码签名授权，仓库写权限失陷可能影响发布链路。归档不是首次安装，也不是手机实际升级。本地运行、签名、GitHub 推送与真机覆盖安装尚待实测。

V11 测试包未签名 SHA256：44b24528442955c513fb22ee705ab8e002d84e574d94e88d78e9756545780233。
