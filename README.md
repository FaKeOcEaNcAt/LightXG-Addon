# LightXG-Addon

LightXG 的公开插件仓库。收录实用插件、趣味插件和其它插件。每个收录插件都必须公开完整源码，并包含开源许可证。插件可包含图片、音频、视频和简单的交互逻辑；独立 Android APK 可选。

```text
functional/<插件代号>/     实用插件
fun/<插件代号>/            趣味插件
other/<插件代号>/          其它插件
```

每个插件的文件位于自己的目录。若提供独立 APK，放在该插件目录下的 `PluginAPK/`，不能代替源码。

- [已收录插件索引](index.json)（供 App 插件商店读取）
- [Addon 开发规范](docs/addon-development.md)
- [Addon 仓库规范](docs/addon-repository.md)
- [插件申请规范](docs/addon-submission.md)
- [清单示例](docs/examples/addon.json)
- [完整插件范本：绳匠专用](fun/rope_maker/)（含插件源码及独立 Android 版）

三份规范目前都是 **v0.1 草案**。仓库开放给插件作者参考和投稿；草案和仓库上线不代表当前 LightXG 版本已经支持安装或运行插件。