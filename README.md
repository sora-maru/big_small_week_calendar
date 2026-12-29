# 大小周日历

一个离线优先的 Android 月历，显示中国农历、传统节日、二十四节气、法定休息日、调休上班日，以及按周交替的大周/小周标识。

## 界面与交互

- 月历在上、所选日期详情在下，点击日期会以动画切换农历、节日和大小周详情。
- 今日始终使用主题主色高亮；手选其他日期使用主色边框标识。
- 支持左右滑动切换月份，离开今天后可通过右下角“今”按钮快速返回。
- 支持跟随系统、浅色和深色三种主题模式。
- 大小周、主题和节假日 API Key 统一放在独立配置页中，不使用设置弹窗。

## 节假日数据

- 主数据源：[天聚数行 TianAPI 节假日接口](https://www.tianapi.com/apiview/139)。普通账号可免费申请，按年一次拉取，不把 Key 写入代码仓库。
- 无 Key 自动更新：`https://api.jiejiariapi.com/v1/holidays/{year}` 公开 JSON 接口。
- 离线兜底：应用内置国务院办公厅已公布的 2025、2026 年放假调休安排。
- 缓存：成功下载后按年份保存在应用私有 `SharedPreferences` 中。下载失败不会覆盖已有数据。

应用每次打开会强制更新当前年份；切换到其他年份时会在缓存缺失或超过 7 天时更新。右上角设置可填写 TianAPI Key 并手动强制更新当前显示年份。

## 构建

```shell
./gradlew testDebugUnitTest assembleDebug
```

Debug APK 输出到 `app/build/outputs/apk/debug/app-debug.apk`。
