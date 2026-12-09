# Demo 37: Struts Boot（main() 启动 + 编程式 Action 注册）

演示 Struts 7.5.0 引入的 **Struts Boot**（WW-5791，官方标注 **experimental**）：
从 `main()` 用内嵌 Tomcat 启动 Struts 应用，Action 用 `ActionRegistry` 在代码里编程式注册，
**不需要 `web.xml`、不需要 `struts.xml`、不需要外部 Servlet 容器**。

## 与传统 Struts web 应用的差别

| 传统（demo-01…demo-36） | Struts Boot（本 demo） |
|---|---|
| `web.xml` 注册 `StrutsPrepareAndExecuteFilter` | 无 web.xml，Boot 自己挂 filter |
| `struts.xml` 声明 action | `ActionRegistry` 编程式注册 |
| 外部 Tomcat / Jetty | 内嵌 Tomcat（`struts2-boot-starter` 自带） |
| war 打包 | jar 打包，可执行 |
| JSP / FreeMarker 视图 | **只有 FreeMarker**（classpath `templates/` 下的 `.ftl`） |
| `jetty:run` 启动 | `main()` 启动 |

## ⚠️ Windows 上无法启动（已知限制）

`StrutsBootServer.createBaseDir()` 在非 POSIX 平台会走：

```java
File dir = Files.createTempDirectory(prefix).toFile();
if (!dir.setReadable(true, true) || !dir.setWritable(true, true) || !dir.setExecutable(true, true)) {
    Files.delete(dir.toPath());
    throw new ConfigurationException("Cannot restrict the Tomcat base directory to its owner: " + dir);
}
```

**实测（Windows 11 + JDK 21）**：`File.setWritable(true, true)` 对**目录恒返回 false**
（对**文件**返回 true；临时目录与普通目录结果一致）⇒ 必然抛
`ConfigurationException: Cannot restrict the Tomcat base directory to its owner`。

这是**上游缺陷**：Apache Struts 的 CI（`.github/workflows/maven.yml`）矩阵是
`runs-on: ubuntu-latest`，从未在 Windows 上跑过这条路径。

⇒ 本 demo 的**纯 Java API 用例**（`BootApiTest`，4 个）在任何平台都能跑；
**启动内嵌 Tomcat 的用例**（`BootServerTest`）用 `@EnabledOnOs({OS.LINUX, OS.MAC})` 跳过。

## 启动（在 Linux / macOS 上）

```bash
# 默认 8080 端口
mvn -pl demo-37-boot exec:java

# 指定端口与监听地址
mvn -pl demo-37-boot exec:java -Dexec.args="--struts.boot.port=9090 --struts.boot.address=127.0.0.1"
```

访问：
- http://localhost:8080/hello.action
- http://localhost:8080/orders/list.action （只允许 GET）
- http://localhost:8080/orders/save.action （只允许 POST）

## 测试

```bash
mvn -pl demo-37-boot test
```

- `BootApiTest`（4 个用例）：`ActionRegistry` / `ActionDefinition` / `NamespaceActions` /
  `BootSettings` / `HttpMethods` 的行为 —— 跨平台。
- `BootServerTest`（1 个用例）：启动内嵌 Tomcat，断言 `/hello.action` 返回 200 且
  FreeMarker 视图渲染出 `Hello, World!` —— **仅 Linux/macOS**。

## 文件清单

- `GreeterApp.java`：应用入口，`main()` 调 `StrutsBoot.run(...)`；
  `actions(ActionRegistry)` 里注册根命名空间的 `hello` 与 `/orders` 命名空间。
- `GreeterAction.java` / `OrderListAction.java` / `OrderSaveAction.java`：普通 POJO Action
  （**不需要实现 `Action` 接口**，Boot 按注册的名字调 `execute()`）。
- `templates/hello.ftl` / `templates/orders/list.ftl` / `templates/orders/edit.ftl`：
  FreeMarker 视图，**必须**放在 classpath 的 `templates/` 下。

## 🔐 视图的 HTML 转义（实测结论）

`GreeterAction.name` 来自请求参数，模板里既有 Struts 标签也有裸 FreeMarker 插值。
实测（Struts 7.5.1）：

| 写法 | 结果 |
|---|---|
| `<@s.property value="greeting"/>` | **已转义**（`Property` 组件 `escapeHtml` 默认 `true`）|
| `${name}`（裸插值）| **已转义**（Struts 的 `FreemarkerManager` 设了 `HTMLOutputFormat` + auto-escaping）|

⚠️ **不要写 `${x?html}`** —— Struts 已开 auto-escaping，FreeMarker 会直接报错：
「Using ?html (legacy escaping) is not allowed when auto-escaping is on with a markup output format (HTML)」。
真要输出原始 HTML 用 `${x?no_esc}`（**自己负责消毒**）。

`FreemarkerEscapingTest`（4 个用例）把这些行为固化成回归测试，
并用「把模板改成 `?no_esc` ⇒ 测试失败」做对照组，证明断言真的在检测未转义输出。

## ⚙️ 模板目录的两个细节（官方文档没写）

1. **Boot 会给结果值自动加 `"templates/"` 前缀** —— 你写 `.success("hello.ftl")`，
   内部变成 `"templates/hello.ftl"`。
   ⇒ **绕过 Boot 自己写 `struts.xml` 时必须写全 `"templates/hello.ftl"`**，
   否则报 `Template not found for name "/hello.ftl"`（本仓库的测试 struts.xml 就踩过）。
2. **Boot 启动时就校验模板存在** —— 路径写错是**启动期** `ConfigurationException`，
   不是访问时才 500。

## 踩坑备忘

1. **`NamespaceActions.action(...)` 返回的是 `ActionDefinition` 而不是 `NamespaceActions`**
   ⇒ 同一命名空间注册多个 action 必须用**块 lambda**，不能链式写：
   ```java
   registry.namespace("/orders", orders -> {
       orders.action("list", A.class).success("orders/list.ftl");
       orders.action("save", B.class).httpMethods(HttpMethods.POST).success("orders/save.ftl");
   });
   ```
2. **`ActionDefinition.ResultDefinition` 是 record**，访问器是 `value()`，不是 `location()`。
3. **`HttpMethods` 是常量持有类，不是枚举** ⇒ 没有 `values()`；
   真正的枚举是 `org.apache.struts2.interceptor.httpmethod.HttpMethod`（9 个值）。
4. **视图只有 `.ftl`**，`templates/` 之外的路径找不到。

## 对应文档

参见 `struts2-learn/52-StrutsBoot.md`
