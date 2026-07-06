# 试衣间 App 规格文档

版本：0

本文档记录当前 Android App 的功能、设计、数据结构和实现细节，用于后续维护、迁移和从零复现同等行为。

## 1. 产品定位

试衣间是一个本地优先的个人衣橱管理和搭配工具。用户可以导入或拍摄衣服图片，按分类、购买时间、收纳位置管理单品，并通过画布模式快速横向滑动不同分类的衣服来搭配。

核心原则：

- 本地存储优先，不依赖后端服务。
- 图片本身不被文字或控件遮挡；信息放在独立信息栏。
- 普通浏览和搭配尽量低干扰；编辑、删除、筛选放到明确入口。
- 导出文件必须人类可读，并可在另一台设备的同一个 App 中导入。
- 正式安装包不内置测试数据；测试数据只存在开发设备的数据目录中。

## 2. 技术栈与工程信息

- 平台：Android 原生应用。
- UI：Jetpack Compose + Material 3。
- 语言：Kotlin。
- 包名：`com.example.shiyijian`。
- 应用名：`试衣间`。
- 最低版本：`minSdk 24`。
- 目标版本：`targetSdk 36`。
- 编译版本：`compileSdk 36`。
- Gradle/依赖版本见 `gradle/libs.versions.toml`。
- 入口 Activity：`com.example.shiyijian.MainActivity`。
- 应用图标来自用户提供的 `image.png`，生成到 `app/src/main/res/mipmap-*` 与 `drawable-nodpi/ic_launcher_image.png`。

主要源码：

- 数据模型：`app/src/main/java/com/example/shiyijian/data/ClothingItem.kt`
- 本地仓库：`app/src/main/java/com/example/shiyijian/data/WardrobeRepository.kt`
- 状态管理：`app/src/main/java/com/example/shiyijian/ui/main/MainScreenViewModel.kt`
- 主界面：`app/src/main/java/com/example/shiyijian/ui/main/MainScreen.kt`
- 主题：`app/src/main/java/com/example/shiyijian/theme/`

## 3. 默认数据

新安装后默认分类只有以下四个：

| id | 名称 |
| --- | --- |
| `top` | 上衣 |
| `bottom` | 下装 |
| `shoes` | 鞋子 |
| `accessory` | 配饰 |

默认收纳位置标签为空。

默认购买时间为空。

正式安装包不得内置测试衣服数据。开发调试设备可保留手动造出的测试数据，但这些数据不能写入源码、资源或首次启动初始化逻辑。

## 4. 数据模型

### 4.1 衣服单品 `ClothingItem`

字段：

- `id`: 字符串 UUID。
- `categoryId`: 分类 id。
- `imagePath`: App 内部文件路径。
- `note`: 备注，可为空。
- `storageLocation`: 收纳位置，可为空。
- `purchaseDateMillis`: 购买日期当天 00:00:00 的毫秒时间戳，可为空。
- `createdAt`: 创建时间毫秒。
- `updatedAt`: 更新时间毫秒。

### 4.2 分类 `WardrobeCategory`

字段：

- `id`: 字符串 UUID 或默认固定 id。
- `name`: 分类名称。
- `createdAt`: 创建时间毫秒。

### 4.3 画布栏 `CanvasLane`

字段：

- `id`: 字符串 UUID；自动栏可使用 `lane_<categoryId>`。
- `categoryId`: 对应分类 id。
- `createdAt`: 创建时间毫秒。

画布栏不是用户手动创建的实体。只要某个分类在当前筛选结果下有衣服，就自动出现该分类的画布栏。保存的画布栏只用于保留栏顺序。

### 4.4 收纳位置标签 `StorageLocationTag`

字段：

- `id`: 字符串 UUID。
- `name`: 标签名称。
- `createdAt`: 创建时间毫秒。

收纳位置标签用于快速填入；衣服上实际保存的是 `storageLocation` 字符串。

### 4.5 设置 `WardrobeSettings`

字段：

- `defaultPurchaseDateMillis`: 新增衣服时默认填入的购买日期，可为空。

## 5. 本地持久化

所有用户数据保存在 App 私有目录 `context.filesDir`：

- `wardrobe_items.json`
- `wardrobe_categories.json`
- `wardrobe_canvas_lanes.json`
- `wardrobe_storage_location_tags.json`
- `wardrobe_settings.json`
- `images/`

图片导入命名：

- 相册导入：`images/gallery_<timestamp>_<uuid>.<ext>`
- 拍照：`images/camera_<timestamp>_<uuid>.jpg`
- 迁移导入：`images/import_<timestamp>_<uuid>.<ext>`

删除衣服时同步删除其图片文件。删除图片时必须限制在 App 内部 `images/` 目录下，避免误删外部文件。

## 6. 首页与导航

首页顶部：

- 标题 `试衣间`。
- 总数 `共 N 件衣服`。
- 导入导出按钮。
- 设置齿轮按钮。

模式切换：

- `衣橱`
- `画布`

右下角悬浮加号用于创建衣服。顶部不再单独显示相册和拍照按钮；点击加号后弹出来源选择。

## 7. 衣橱模式

衣橱按分类连续展示：

- 标题格式：`分类名（数量）`。
- 右侧有查看全部、添加、更多设置入口。
- 分类下方横向滚动展示该分类所有图片缩略图。
- 分类没有衣服时显示空状态条。
- 分类展示顺序来自 `wardrobe_categories.json` 中保存的分类顺序。

点击分类的查看全部进入分类详情页。

在某个分类下点击新增衣服，新增弹窗的分类必须自动选中当前分类。

## 8. 衣服卡片与详情

分类详情页中的衣服以统一大小资料卡展示：

- 上半部分为图片，无遮挡。
- 下半部分信息栏只显示收纳位置和购买时间。
- 编辑和删除按钮在信息栏内。
- 备注、分类等更多信息只在编辑详情弹窗中显示。

缩略图规则：

- 非排序模式点击图片打开大图预览。
- 排序模式下图片点击禁用，整张卡片用于拖动排序。

详情弹窗：

- 显示大预览图。
- 可编辑分类、备注、收纳位置、购买时间。
- 可删除衣服。
- 可旋转图片。

## 9. 图片功能

### 9.1 导入和拍照

用户通过加号选择：

- 相册。
- 拍照。

导入或拍照后进入新增衣服弹窗。

### 9.2 旋转

新增和编辑弹窗都提供：

- 左转 90 度。
- 右转 90 度。

旋转后弹窗内图片必须实时刷新，不需要关闭弹窗再打开。

实现要求：

- 只允许旋转 App 内部 `images/` 目录下的文件。
- 根据原文件扩展名选择压缩格式：`png` 保持 PNG，`webp` 使用 WebP，其他默认 JPEG。
- 旋转成功后更新对应衣服的 `updatedAt`，触发 UI 刷新。

### 9.3 大图查看和保存

点击缩略图打开全屏大图对话框：

- 支持双指缩放和平移。
- 缩放范围：`1x` 到 `8x`。
- 缩放回 `1x` 时平移归零。
- 顶部显示关闭和保存按钮。
- 保存直接写入系统相册。

保存路径：

- Android 10 及以上：`Pictures/试衣间/试衣间图片_yyyyMMdd_HHmmss.<ext>`
- Android 9 及以下：写入外部图片媒体库，并按需请求 `WRITE_EXTERNAL_STORAGE`。

## 10. 购买时间

购买时间是可选字段。

输入方式：

- 手动输入 `yyyy-MM-dd`。
- 点击日历按钮滑动选择日期。
- 点击清空按钮置空。

所有日期保存前归一化到当天 00:00:00。

筛选模式：

- 全部。
- 时间段：开始日期到结束日期，闭区间。
- 早于：早于或等于指定日期。
- 晚于：晚于或等于指定日期。
- 未填写。

如果时间段输入开始日期晚于结束日期，ViewModel 层会自动交换开始和结束。

默认购买时间：

- 在设置中维护。
- 新增衣服时自动填入。
- 可为空。

## 11. 收纳位置

每件衣服可维护一个收纳位置字符串，可为空。

新增和编辑衣服时：

- 可以手动输入收纳位置。
- 可以点击已有收纳位置标签快速填入。
- 当前输入不为空且不存在同名标签时，可以点击 `存为标签`。

设置中统一管理收纳位置标签：

- 新增标签。
- 重命名标签。
- 删除标签。

重命名收纳位置标签时，所有完全匹配旧标签名的衣服同步改为新标签名。

删除收纳位置标签时，所有完全匹配该标签名的衣服的收纳位置清空。

筛选支持：

- 全部。
- 未填写。
- 指定收纳位置。
- 手动输入位置筛选。

## 12. 设置

首页齿轮打开设置弹窗。设置内容从上到下：

1. 筛选与默认。
2. 分类管理。
3. 收纳位置管理。

筛选与默认：

- `筛选` 行显示当前购买时间和收纳位置筛选摘要。
- `默认购买时间` 行显示当前默认值或 `空`。

分类管理：

- 可以新增分类。
- 可以重命名分类。
- 可以删除分类。
- 可以通过上移、下移按钮调整分类顺序。
- 分类顺序保存后直接映射到衣橱首页的分类展示顺序。
- 至少保留一个分类。
- 删除分类时，该分类下衣服移动到剩余分类中的第一个分类。
- 分类名不能为空且不能重复。

## 13. 画布模式

画布模式用于快速搭配。

画布栏生成规则：

- 对当前筛选后的衣服集合按分类生成。
- 只有分类下存在衣服时才显示对应画布栏。
- 保存过顺序的栏优先按保存顺序展示。
- 新出现的有衣服分类按当前分类顺序追加在末尾。
- 如果还没有保存过画布栏顺序，画布默认顺序跟随当前分类顺序。

画布栏布局：

- 左侧固定宽度显示分类名和上下移动按钮。
- 中间只展示一个衣服图片，不显示衣服信息。
- 右侧显示 `查看全部` 按钮。
- 每栏高度约 `178dp`。
- 中间图片用 `ContentScale.Fit`，用于不同栏的衣服对齐观察。

画布栏交互：

- 中间区域水平滑动浏览该分类全部单品。
- 点击中间图片打开大图。
- 点击右侧 `查看全部` 进入该分类的全部单品页面。
- 在该页面点击某个单品后返回画布并把对应画布栏滚动到该单品。
- 左侧上下按钮可调整画布栏顺序。
- 左侧分类区域也支持垂直拖动，拖动超过约 `44dp` 后上移或下移一格。

## 14. 分类全部单品页

入口：

- 衣橱分类的查看全部。
- 画布栏右侧的查看全部。

标题格式：`分类名（数量）`。

底部固定操作区：

- `拖动排序` / `完成排序`。
- `筛选`。

筛选按钮打开同一套筛选弹窗。

从画布进入时：

- 页面仍显示与衣橱一致的资料卡。
- 点击某个单品后返回画布，并让画布栏跳转到该单品。

## 15. 单品拖动排序

分类全部单品页支持拖动排序。

排序模式不是线性交换，而是画布式二维拖拽：

1. 按住卡片。
2. 卡片放大到约 `1.06x`。
3. 阴影提升到约 `14dp`。
4. 根据横向位移产生轻微旋转，范围约 `-4` 到 `4` 度。
5. 被拖动卡片跟随手指自由移动。
6. 其它卡片基于目标槽位自动避让。
7. 松手后被拖动卡片使用 spring 吸附到目标槽位。

布局算法：

- 排序模式使用手写二维网格，不使用 `LazyVerticalGrid` 的线性 `animateItem` 交换。
- 最小卡片宽度约 `142dp`。
- 间距约 `10dp`。
- 卡片高度 = 卡片宽度 + `76dp` 信息栏。
- 根据容器宽度计算列数。
- 拖动中心点通过二维槽位计算目标 index。
- 每个卡片使用稳定 key，避免 Compose 状态复用造成空槽或错位。

状态规则：

- 拖动期间只更新页面草稿顺序。
- 不点击 `完成排序` 不写入本地 JSON。
- 点击 `完成排序` 后才调用 `reorderItems` 持久化。
- 退出排序模式但没有变化时只切换模式，不写入。

动画规则：

- 其它卡片避让：spring，阻尼约 `0.9`，刚度约 `520`。
- 松手吸附：spring，阻尼约 `0.78`，刚度约 `420`。
- 手势使用底层 pointer 事件，按下后立即由卡片接管移动，避免外层滚动抢走横向或斜向长拖动。

## 16. 导入导出

导入导出入口在首页顶部。

导出文件：

- 文件名建议：`试衣间衣橱导出_yyyyMMdd_HHmm.zip`。
- ZIP 内包含：
  - `README.txt`
  - `wardrobe_manifest.json`
  - `images/<itemId>.<ext>`

`wardrobe_manifest.json` 必须人类可读，使用 `toString(2)` 格式化。

manifest 顶层字段：

- `format`: 固定为 `shiyijian-wardrobe-export`。
- `version`: 当前为 `1`。
- `exportedAt`: 导出时间毫秒。
- `categories`
- `items`
- `canvasLanes`
- `storageLocationTags`
- `settings`

衣服导出字段：

- `id`
- `categoryId`
- `categoryName`
- `imageFile`
- `note`
- `storageLocation`
- `purchaseDate`
- `purchaseDateMillis`
- `createdAt`
- `updatedAt`

导入规则：

- 缺少 `wardrobe_manifest.json` 时导入失败。
- 只导入存在图片文件的衣服。
- 分类优先按名称合并；没有同名分类时新增。
- 收纳位置标签按名称去重。
- id 冲突时生成新 UUID。
- 图片复制到当前设备 App 内部 `images/` 目录。
- 导入后的衣服按 `createdAt` 降序排列。
- 导入设置会覆盖默认购买时间。

## 17. 视觉设计

整体方向：衣橱工作台。

设计目标：

- 日常管理界面安静、清晰、密度稳定。
- 卡片尺寸统一，避免因为备注等信息长度不同导致布局跳动。
- 图片是主角，文本信息只提供必要识别。
- 设置、筛选、导入导出作为工具入口，不做营销式布局。

颜色：

- 主色：`WardrobeGreen #1F6B58`
- 辅色：`Cedar #8A5A44`
- 第三色：`Denim #35658A`
- 浅色背景：`LinenBackground #F8FAF8`
- 文字：`Ink #17201D`
- 暗色模式使用对应浅色主色和深背景。

字体：

- 使用系统默认字体。
- `titleLarge`: 22sp / 28sp，SemiBold。
- `bodyLarge`: 16sp / 24sp。
- `labelLarge`: 14sp / 20sp，Medium。
- 字距为 0。

控件规则：

- 工具类动作使用图标按钮或图标加文字按钮。
- 卡片圆角约 `8dp`。
- 图片圆角约 `6-8dp`。
- 避免卡片套卡片。
- 文本在小容器内必须单行省略或两行限制，避免溢出。

## 18. 权限和系统集成

Manifest：

- `WRITE_EXTERNAL_STORAGE` 仅用于 Android 9 及以下，`maxSdkVersion=28`。
- `FileProvider` 用于相机输出文件。
- `allowBackup=true`。

相册保存：

- Android 10 及以上通过 `MediaStore` 和 `RELATIVE_PATH` 写入。
- Android 9 及以下按需请求外部存储写权限。

## 19. 构建、运行、验证

构建 debug APK：

```bash
./gradlew :app:assembleDebug
```

完整本地验证：

```bash
./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug
```

安装到已连接设备：

```bash
/home/baai/Android/Sdk/platform-tools/adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
```

启动：

```bash
/home/baai/Android/Sdk/platform-tools/adb -s emulator-5554 shell monkey -p com.example.shiyijian 1
```

注意：开发复测时使用 `adb install -r` 覆盖安装，不清除数据，以保留本机手动造的测试数据。验证正式首次安装效果时必须清空应用数据或使用新设备。

## 20. 版本 0 验收清单

- 新安装默认只有上衣、下装、鞋子、配饰四个分类。
- 新安装默认没有收纳位置标签、没有衣服测试数据。
- 可以从相册或相机新增衣服。
- 在分类下新增衣服时分类自动选中当前分类。
- 衣服可维护备注、分类、收纳位置、购买时间。
- 购买时间可手动输入、日历选择、清空。
- 可以设置默认购买时间。
- 可以按购买时间和收纳位置筛选。
- 可以统一管理分类和收纳位置标签。
- 设置中可以调整分类顺序，衣橱页立即按新顺序展示分类。
- 衣服卡片尺寸统一，只显示位置和购买时间。
- 点击缩略图进入可缩放大图，大图可保存到相册。
- 新增和编辑弹窗中图片旋转后实时刷新。
- 画布自动显示有衣服的分类栏。
- 画布栏中间只显示图片，不显示文字信息。
- 画布栏可调顺序。
- 画布查看全部页面可选中单品并回到画布对应位置。
- 分类全部单品页可拖动排序，横向、纵向、斜向拖动都能触发避让和吸附。
- 排序只有点击 `完成排序` 才真实写入。
- 导出 ZIP 内 manifest 可读，且能导入另一台设备。
- 完整 Gradle 验证命令通过。
