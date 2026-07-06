# 试衣间

试衣间是一个本地优先的 Android 衣橱管理和搭配 App。它用于记录衣服图片、分类、收纳位置、购买时间，并通过画布模式把不同分类的衣服横向滑动对齐，快速试搭。

## 主要功能

- 添加衣服：从相册导入或拍照，填写分类、备注、收纳位置、购买时间。
- 衣橱浏览：按分类展示所有单品，支持进入分类查看全部。
- 画布搭配：自动按有衣服的分类生成画布栏，每栏可滑动切换单品。
- 大图查看：点击图片可放大、缩小、平移查看，并保存到系统相册。
- 图片旋转：新增和编辑衣服时可左转或右转图片。
- 筛选：按购买时间和收纳位置筛选衣服。
- 批量编辑：分类详情页可多选衣服，批量修改收纳位置、购买时间，或批量删除。
- 设置管理：统一管理分类、分类顺序、收纳位置标签、筛选和默认购买时间。
- 数据迁移：导出人类可读的 ZIP 迁移文件，再导入到其他设备。

## 快速使用

项目根目录会放置最新构建出的安装包：

```bash
试衣间.apk
```

把这个 APK 发送到 Android 手机后安装即可。首次安装默认只有 `上衣`、`下装`、`鞋子`、`配饰` 四个分类，不包含测试数据。

如果手机无法直接安装，需要在系统设置里允许从当前来源安装应用。

## 本机运行

连接 Android 设备或启动模拟器后，在项目根目录执行：

```bash
./gradlew :app:assembleDebug
cp app/build/outputs/apk/debug/app-debug.apk 试衣间.apk
adb install -r 试衣间.apk
adb shell am start -n com.example.shiyijian/.MainActivity
```

`-r` 表示覆盖安装，不会清除已有 App 数据。

## 开发验证

常用检查命令：

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug
```

每次构建完成后，把最新 APK 复制到项目根目录：

```bash
cp app/build/outputs/apk/debug/app-debug.apk 试衣间.apk
```

## 数据说明

App 数据默认保存在 Android 应用私有目录中，不依赖服务器。删除衣服时会删除对应的 App 内部图片文件。

导出功能会生成 ZIP 文件，包含：

- `README.txt`
- `wardrobe_manifest.json`
- `images/` 下的衣服图片

`wardrobe_manifest.json` 使用缩进格式保存，便于人工查看，也可被同一个 App 导入实现跨设备迁移。

## 详细规格

完整功能、数据模型和交互细节见：

```bash
docs/APP_SPEC.md
```
