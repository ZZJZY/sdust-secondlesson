# 自定义脚本

二课助手在「开发者选项」中提供一个可选的 JavaScript 脚本功能，用于在设备本地执行简单的自动化或数据处理。该功能默认隐藏，需要手动解锁。

## 解锁与关闭

1. 设置 → 关于
2. 连续点击版本号 7 次（第 4 次起会提示剩余次数）
3. 返回设置，出现「自定义脚本（实验性）」入口

应用冷启动时，如果**只有一个登录账号且没有任何自定义脚本**，开发者选项会自动关闭；满足其他条件时会保留。

## 运行环境

- 引擎：Mozilla Rhino 1.7.15.1，解释执行
- 脚本保存在应用私有目录 `dev_scripts/<名称>.js`
- 运行在后台线程，界面不会卡住
- 不会自动运行，必须在脚本列表或编辑页手动点击「运行」
- 脚本与应用拥有相同的本地权限，可以读取当前账号的 token、密码等设置，**请只运行自己编写或信任的代码**

## API

### log(...)

输出一行文本到「运行结果」。

```js
log("hello", 1 + 1);
```

### prefs

读写当前账号的本地设置。

| 方法 | 说明 |
| --- | --- |
| `prefs.get(key)` | 读取字符串，不存在返回 `undefined` |
| `prefs.set(key, value)` | 按值类型写入字符串 / 布尔 / 整数 / 小数 |
| `prefs.getBool(key, def)` | 读取布尔，默认 `def` |
| `prefs.getInt(key, def)` | 读取整数，默认 `def` |
| `prefs.remove(key)` | 删除键 |

> 请使用 `set` 写入布尔或数字，不要用字符串去覆盖布尔/数值键。

### account

| 方法 | 说明 |
| --- | --- |
| `account.current()` | 当前账号 id |
| `account.user()` | 当前账号学号 |
| `account.list()` | 全部账号 id，逗号分隔 |

### app

| 属性 | 说明 |
| --- | --- |
| `app.version` | 版本名，如 `2.5.0` |
| `app.packageName` | 应用包名 |

## 示例

### 查看账号与收藏概况

```js
log("账号: " + account.user());
var fav = prefs.get("favorites");
if (fav) {
  var list = JSON.parse(fav);
  log("收藏数量: " + list.length);
  for (var i = 0; i < list.length; i++) {
    log((i + 1) + ". " + list[i].name);
  }
} else {
  log("还没有收藏");
}
```

### 切换界面效果开关

```js
log("液态玻璃: " + prefs.getBool("glass_ui", true));
prefs.set("glass_ui", false);
log("已关闭液态玻璃，重新进入界面后生效");
```

### 读取主题设置

```js
log("主题模式: " + prefs.get("theme_mode"));
log("强调色: " + prefs.getInt("accent", 0).toString(16));
```

## 限制与注意

- 只暴露 `log`、`prefs`、`account`、`app`，没有网络、文件系统或 Java 反射能力
- 死循环等阻塞脚本会占住后台线程，必要时请强制停止应用
- 脚本目录随应用卸载删除；升级安装会保留
- 开发者选项与脚本属于实验性功能，行为可能随版本调整
