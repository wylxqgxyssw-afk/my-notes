# 记录2（有点空・录2）独立维护规则

只在 record2 分支维护记录2；main 为记录1，不合并、不覆盖。记录2默认 Supabase 项目 xzrlqxrfkccswybiowhc；不得使用旧数据库。当前网页 1.0.0.8 / 1.0.171。每次更新以本分支最新 index.html、version.json、manifest.webmanifest、service-worker.js 为基线。保留登录、云同步及已验收功能。版本、图标、名称同步核对。原 main 的旧 APK 与旧原生发布器不得作为记录2发布产物。记录2 Android 包名、签名及发布地址必须经真实旧包验证。禁止上传密码、签名私钥、service_role、数据库备份和真实用户数据。独立 Pages 地址及浏览器存储隔离尚未完成；不得将分支归档视为上线。原规则仅作历史参考，以本段隔离要求优先。

# 有点空-记录｜持续维护规则

本仓库是记录软件 my-notes，不是第四声AI。每次维护先读取 main 最新源码、version.json、client/version.json 及本文件，禁止拿旧版本覆盖最新功能。

## 每次更新必须检查两条通道
- 网页通道：功能、界面、布局、一般逻辑改动，修改最新 index.html，并同步 version.json 与 service-worker.js。沿用现有递增内部编号与四段展示编号。保留现有登录、同步、缓存和数据。
- 安卓客户端通道：只要要求变更应用名称、桌面图标、原生系统栏、安装/下载逻辑等原生内容，必须同时检查并处理安卓客户端；不得只修改网页 manifest 和 HTML 后就称手机桌面名称/图标已更新。
- 软件整体改名或换图标默认包括网页、电脑 PWA 和安卓桌面；如果只改其中一端，必须明确说明。
- 安卓端必须保留 com.diyrecord.client、原签名和原有数据；versionCode 必须大于已发布客户端。新版由原软件提示、点击后进入 Android 系统覆盖安装。不要要求卸载旧版。
- 复用 tools/native/DIYRecord-NativeBridge-V11.cmd 及既有本地签名发布器。手机客户端发布任务协议见 tools/native/README.md。网页更新不必重复生成 APK。
- 用户明确希望减少重复操作：桥接器采用持续授权的工作方式，不重复要求输入 YES；安卓系统的安装确认以及平台必要授权仍保留。仅签名和发布确切经审核的客户端构建，不允许把任意下载文件当作可信更新。
- 每次发布前核实最新 main 与客户端版本；发布后核对实际提交、Pages 部署、客户端 APK 与 version.json 的一致性。区分源码测试、部署成功和真实设备安装验证。
- 不得上传签名私钥、密码、令牌、.env、真实用户数据。此仓库公开；签名留在用户电脑。保护仓库写权限，审查每次原生构建来源。SHA256 只能检验完整性，不能独立证明发布者身份。
- 本次仅添加长期维护文件，不改变网页或 APK 版本。V11 桥接器仍需首次在用户 Windows 电脑运行并验证，不能将预期自动化说成已实测。

## Windows 双软件独立入口 V3（2026-12-08）
- 电脑最终入口统一使用 YouDianKong-DualDesktop-V3.cmd，取代此前交互电脑 V1/V2；仅安装一次。禁止把 my-notes 与 fourth-tone-web 的 URL 或浏览器配置混用。
- 固定启动 URL：记录 https://wylxqgxyssw-afk.github.io/my-notes/；交互 https://wylxqgxyssw-afk.github.io/fourth-tone-web/。分别使用独立 Edge user-data-dir：%LOCALAPPDATA%\\YouDianKong\\DualDesktopV3\\Record\\EdgeProfile 和 Interaction\\EdgeProfile；不借用旧 PWA app-id 或对方 profile。不清除原配置及数据；新配置可能需要首次登录。
- 电脑名称/图标由各自发布仓库的 manifest.webmanifest 决定。每次发布修改名称或图标时同步对应 manifest 和实际 PNG，保留 app id/scope/start_url；本地 V3 计划任务 YouDianKong-DualDesktopV3 每 5 分钟及登录时同步各自名称与按 SHA256 命名的 ICO。只读 HTTPS manifest/PNG，不下载执行远程脚本；网络失败保留缓存并重试。旧桌面入口备份，任务栏旧固定项需用户取消固定，运行中 Edge 分组和 Windows 图标缓存需实测。
- 网页内容仍沿用各自版本更新流程；手机仍沿用各自原生签名、版本、更新桥接，不因本次 Windows 入口修复重打包。交互的加密入口与 release.json 完整性字段不得为桌面修复而改动。任何跨软件更新均分别核对仓库与目标端。V3 安装、网络、登录、任务栏和热更新必须在真实 Windows 验证。

## 1.0.0.9 Windows 高 DPI 修复
桌面外壳应使用嵌入式 PerMonitorV2 应用清单（旧系统回退 true/pm），启动后用 GetWindowDpiAwarenessContext 验证。避免 Windows 位图放大模糊。保持原 EXE 路径、端口、图标、WebView2 profile 与登录数据。仅网页版本更新不等于桌面原生外壳升级；首次需要本地安装 DPI 修复。Android 不受该 Windows 修复影响。角色扮演网页及原生 APK 不在本次发布范围。
