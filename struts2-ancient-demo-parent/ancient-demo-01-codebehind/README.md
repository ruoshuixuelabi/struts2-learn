# ancient-demo-01: CodeBehind 零配置插件

> **远古版本（Struts 2.3.37）**演示 `struts2-codebehind-plugin`：让 Action 无需在 `struts.xml` 中显式配置，由插件按"约定"自动映射 URL 与 JSP。

---

## 1. 一句话定位

**CodeBehind 插件**（`struts2-codebehind-plugin`）是 Struts 2.3 时代的"零配置"实验：通过类路径扫描 + 命名约定，把 `IndexAction` 自动映射到 `/index.action` + `/WEB-INF/content/index.jsp`，无需任何 XML 声明。本 demo 用两个 Action（一个显式配置 `hello.action`、一个约定映射 `index.action`）对比展示。

**⚠️ 该插件在 Struts 2.5 已被移除**——后续版本改用 Convention 插件（`struts2-convention-plugin`）承担"约定优于配置"的职责。

## 2. 学习目标

读完本 demo，你应该能：

- 理解 Struts 2.3 时代"约定优于配置"理念的早期尝试
- 掌握 CodeBehind 插件的**类路径扫描 + JSP 命名约定**机制
- 看懂 `web.xml` 的 `actionPackages` init-param 如何限定扫描范围
- 区分 CodeBehind（2.5 前移除）vs Convention（2.5+ 替代品）的设计哲学差异
- 复现"显式 XML 配置 vs 插件约定"在同一项目里的混合用法

## 3. 前置依赖

| 项 | 版本/规格 |
|---|---|
| Struts 2 | **2.3.37**（2018 EOL） |
| JDK | **1.8**（父 POM 写 JDK 7 但子模块实际编 1.8，详见 §10） |
| Servlet API | **javax.servlet 3.1.0**（`javax.servlet-api`，非 jakarta） |
| JSP API | javax.servlet.jsp-api 2.3.3 |
| 容器 | **Jetty 9.2.30.v20200428**（嵌入式，maven plugin） |
| 测试 | JUnit 4.12（StrutsTestCase 测试代码**已注释**，详见 §8） |
| 关键插件 | `struts2-codebehind-plugin:2.3.37` |

## 4. 项目结构

```
ancient-demo-01-codebehind/
├── pom.xml                                       # 子 POM（依赖 + Jetty plugin）
├── src/main/java/com/example/learn/struts2/ancient01/
│   ├── HelloAction.java                          # 显式 XML 配置的 Action
│   └── IndexAction.java                          # 纯约定映射的 Action
├── src/main/resources/
│   └── struts.xml                                # Struts 路由配置（DTD 2.3）
├── src/main/webapp/
│   ├── index.jsp                                 # CodeBehind 约定找到的 JSP
│   ├── hello.jsp                                 # 显式 result 指向的 JSP
│   └── WEB-INF/
│       └── web.xml                               # 注册 StrutsPrepareAndExecuteFilter
└── src/test/java/.../ancient01/
    └── HelloActionTest.java                      # 注释态，详见 §8
```

### 4.1 文件作用逐项

| 文件 | 作用 |
|------|------|
| `HelloAction.java` | 显式配置在 `struts.xml` 里的 Action；提供 `message` 字段给 JSP 渲染 |
| `IndexAction.java` | **未在 `struts.xml` 中配置**，靠 CodeBehind 约定被自动发现 |
| `struts.xml` | DTD 2.3；`<constant name="struts.codebehind" value="true" />` 启用插件；只显式声明了 `hello` action |
| `index.jsp` | 放在 webapp 根目录，被 CodeBehind 按命名约定匹配到 `/index.action` |
| `hello.jsp` | 显式 `<result>/hello.jsp</result>` 的目标视图 |
| `web.xml` | 注册 `StrutsPrepareAndExecuteFilter`（**注意带 `.ng` 段**，详见 §7）；通过 `<init-param>actionPackages</init-param>` 限定扫描包 |

## 5. 编译与运行

### 5.1 编译（仅打包，不启动）

```bash
# 在 ancient 父项目根目录 struts2/demos/struts2-ancient-demo-parent/
mvn -pl ancient-demo-01-codebehind -am install -DskipTests
```

### 5.2 运行（嵌入式 Jetty 9）

```bash
# 方式 1：在子模块目录下
cd struts2/demos/struts2-ancient-demo-parent/ancient-demo-01-codebehind
mvn jetty:run

# 方式 2：在父项目目录下
mvn -pl ancient-demo-01-codebehind jetty:run
```

Jetty 9.2.30 启动较慢（5-10 秒），控制台看到 `Started ServerConnector@...` 后即可访问。

### 5.3 访问 URL

| URL | 触发路径 | 备注 |
|-----|----------|------|
| http://localhost:8080/ancient-demo-01-codebehind/hello.action | `struts.xml` 显式 `<action name="hello">` → `HelloAction.execute()` → `/hello.jsp` | 显式配置路径 |
| http://localhost:8080/ancient-demo-01-codebehind/index.action | **CodeBehind 约定**：扫描 `IndexAction` → 命名匹配 `/index.action` → 找 `/index.jsp` | 无 XML 配置路径 |
| http://localhost:8080/ancient-demo-01-codebehind/ | 默认 welcome file（取决于 webapp） | — |

### 5.4 启动输出示例

```
[INFO] --- jetty-maven-plugin:9.2.30.v20200428:run (default-cli) @ ancient-demo-01-codebehind ---
[INFO] Configuring Jetty for project: ancient-demo-01-codebehind
[INFO] Context path = /ancient-demo-01-codebehind
[INFO] Webapp directory = ...
[INFO] Started ServerConnector@5b46476e{HTTP/1.1,[http/1.1]}{0.0.0.0:8080}
[INFO] Started Jetty Server
```

## 6. 核心机制讲解

### 6.1 CodeBehind 插件的两条规则

本 demo 演示 CodeBehind 的两个核心约定：

**规则 A：Action 类自动映射为同名 URL**

`IndexAction` 类在包 `com.example.learn.struts2.ancient01`（由 `web.xml` 的 `actionPackages` 限定扫描范围）被发现后，CodeBehind 自动生成 URL 映射：`/index.action` → `IndexAction`。**完全无需在 `struts.xml` 写任何 `<action>` 标签**。

**规则 B：JSP 命名约定**

`IndexAction` 默认 result 查找 `/WEB-INF/content/<action-name>.jsp`，如果找不到，再 fallback 到 webapp 根目录的 `<action-name>.jsp`。本 demo 把 `index.jsp` 放在 webapp 根目录，命中 fallback。

### 6.2 关键代码逐文件解析

#### 6.2.1 `web.xml` 的 `actionPackages` init-param（关键）

```xml
<filter>
    <filter-name>struts2</filter-name>
    <filter-class>org.apache.struts2.dispatcher.ng.filter.StrutsPrepareAndExecuteFilter</filter-class>
    <init-param>
        <param-name>actionPackages</param-name>
        <param-value>com.example.learn.struts2.ancient01</param-value>
    </init-param>
</filter>
```

**这是 CodeBehind 插件的"扫描白名单"**——只有这个包下的 Action 才会被自动发现。没有这个 init-param，CodeBehind 会扫描整个 classpath（慢、可能误映射）。

#### 6.2.2 `struts.xml` 的 `struts.codebehind` 常量

```xml
<constant name="struts.codebehind" value="true" />
```

该常量**不是必须的**——CodeBehind 插件 jar 一旦在 classpath 里，扫描逻辑就生效。但显式声明有助于其他读者快速识别"本项目使用了零配置插件"。

#### 6.2.3 `IndexAction.java` 的"极简主义"

```java
public class IndexAction extends ActionSupport {
    public String execute() { return SUCCESS; }
}
```

**没有 setter、没有字段、没有 result 注解**——纯粹靠约定。这就是 CodeBehind 的卖点：新人写一个 Action 类、丢一个同名 JSP，就能访问。

#### 6.2.4 `HelloAction.java` 的"传统派"

```java
public class HelloAction extends ActionSupport {
    private String message = "CodeBehind Plugin Demo (Struts 2.3.37)";
    public String execute() { return SUCCESS; }
    public String getMessage() { return message; }
}
```

被显式在 `struts.xml` 配置（`<action name="hello" class="...HelloAction">`），需要写 `getMessage()` 才能被 JSP 的 `<s:property value="message"/>` 读到。

### 6.3 JSP 端：Struts 标签 vs EL

`hello.jsp` 同时展示了**Struts 标签**和 **EL 表达式**两种取值方式：

```jsp
<%@ taglib prefix="s" uri="/struts-tags" %>
<p>message (Struts 标签)：<s:property value="message"/></p>
<p>message (EL)：${message}</p>
```

两条输出**应该一致**——Struts 标签内部走 OGNL/ValueStack，EL 走 JSP 内置机制。两者都是"栈顶 Action 的 message 属性"。

## 7. 与主线 Struts 7.5.1 的关键差异

### 7.1 包路径：`com.opensymphony.xwork2` vs `org.apache.struts2`

本 demo 的 `HelloAction`、`IndexAction` 都是：

```java
import com.opensymphony.xwork2.ActionSupport;
```

主线 Struts 7.5.1 已经把 XWork 2 合并到 Struts 2 内部，**所有 Action 必须改为**：

```java
import org.apache.struts2.ActionSupport;
```

包名迁移详见 [`struts2-demo-parent/STRUTS-7-MIGRATION.md`](../struts2-demo-parent/STRUTS-7-MIGRATION.md) §2。

### 7.2 Filter 类名：`.ng.` 段已移除

本 demo 的 `web.xml`：

```xml
<filter-class>org.apache.struts2.dispatcher.ng.filter.StrutsPrepareAndExecuteFilter</filter-class>
```

主线 Struts 7.5.1 的全类名变成：

```xml
<filter-class>org.apache.struts2.dispatcher.filter.StrutsPrepareAndExecuteFilter</filter-class>
```

少了 `.ng` 段。`.ng` 是 Struts 2.5 之前的实验性命名空间，2.5 起合并。

### 7.3 DTD 版本：2.3 vs 6.0

`struts.xml` 的 DOCTYPE：

```xml
<!DOCTYPE struts PUBLIC
        "-//Apache Software Foundation//DTD Struts Configuration 2.3//EN"
        "http://struts.apache.org/dtds/struts-2.3.dtd">
```

主线 Struts 7.5.1 必须改成：

```xml
<!DOCTYPE struts PUBLIC
        "-//Apache Software Foundation//DTD Struts Configuration 6.0//EN"
        "https://struts.apache.org/dtds/struts-6.0.dtd">
```

### 7.4 Servlet API：javax vs jakarta

本 demo：

```xml
<dependency>
    <groupId>javax.servlet</groupId>
    <artifactId>javax.servlet-api</artifactId>
    <version>3.1.0</version>
    <scope>provided</scope>
</dependency>
```

主线 Struts 7.5.1：

```xml
<dependency>
    <groupId>jakarta.servlet</groupId>
    <artifactId>jakarta.servlet-api</artifactId>
    <version>6.0.0</version>
    <scope>provided</scope>
</dependency>
```

Java EE 移交 Eclipse 基金会后，`javax.*` 全部改 `jakarta.*`。

### 7.5 Jetty 版本：9.2 vs 12

本 demo：Jetty 9.2.30.v20200428（**javax.servlet 3.1 兼容**）
主线：Jetty 12.0.3（**jakarta.servlet 6 兼容**）

Jetty 10 是分水岭——Jetty 9.x = javax.servlet；Jetty 11 = 过渡；Jetty 12 = 纯 jakarta。

## 8. 测试验证

### 8.1 当前测试状态

`src/test/java/.../ancient01/HelloActionTest.java` **整段被注释**，因为 Struts 2.3.37 自带的 `org.apache.struts2.StrutsTestCase` 在 Jetty 9.2.30 + Servlet 3.1 环境下**初始化会失败**（classloader 冲突）。

```java
//package com.example.learn.struts2.ancient01;
//
//import org.apache.struts2.StrutsTestCase;
//import org.junit.Test;
//
//public class HelloActionTest extends StrutsTestCase {
//    @Override
//    protected String getConfigPath() { return "struts.xml"; }
//
//    @Test
//    public void testHelloAction() throws Exception {
//        String result = executeAction("/hello.action");
//        assertEquals("success", result);
//    }
//}
```

### 8.2 推荐的替代验证手段

```bash
# 编译期验证（最快）
mvn -pl ancient-demo-01-codebehind test-compile

# 启动后人工 curl 验证
mvn -pl ancient-demo-01-codebehind jetty:run &
sleep 10
curl -i http://localhost:8080/ancient-demo-01-codebehind/hello.action
curl -i http://localhost:8080/ancient-demo-01-codebehind/index.action
```

预期：两条 URL 都返回 HTTP 200，HTML body 包含对应的标题和消息。

## 9. 常见问题

### 9.1 启动报错：`java.lang.ClassNotFoundException: javax.faces...`

ancient-demo-01 **不应该**出现这个错——只有 ancient-demo-02（JSF 桥接）才有这个依赖。如果混用了别的 demo 的 jar，需要 `mvn clean` 后重试。

### 9.2 访问 `/index.action` 返回 404

最常见原因：**`actionPackages` 配置错了**。检查 `web.xml` 的 init-param 是否与 `IndexAction` 的实际包名一致。

### 9.3 访问 `/index.action` 返回 200 但 JSP 不对

CodeBehind 找 JSP 的 fallback 路径是 webapp 根目录。如果 webapp 里**同时存在** `/index.jsp` 和 `/WEB-INF/content/index.jsp`，前者会被优先生效。

### 9.4 Jetty 9 启动报 Servlet API 冲突

如果本地 Maven 缓存里同时有 `javax.servlet:servlet-api` 和 `org.jboss.spec.javax.servlet:jboss-servlet-api_2.5_spec`，可能冲突。本 demo 用前者（`javax.servlet-api`），应该 OK。

### 9.5 编译期 `package com.opensymphony.xwork2 does not exist`

只有从 2.3.x 升级到 7.x 时才会出现。本 demo 是 2.3.37，不会有这个问题。如果遇到，说明 struts2-core jar 没下载完整，重新 `mvn clean install`。

## 10. 历史背景

### 10.1 为什么 ancient 父 POM 写 JDK 7 但子模块实际编 1.8？

`struts2-ancient-demo-parent/pom.xml` 的注释明确写了：

```xml
<!--
    Struts 2.3.37 远古版本父 POM：
    - 原始设计目标：JDK 7 + javax.servlet 3.1 + Tomcat 8.5
-->
```

但实际子模块的 `maven.compiler.source` 都覆盖成 `1.8`，因为：

1. **JDK 7 已 EOL**，现代开发机几乎都没有 JDK 7 工具链
2. **Maven 3.9+ 要求编译期 JDK ≥ 7**，但**开发机 JDK ≥ 11 才是主流**
3. 保留 `1.8` 编译目标是**最低公约数**——既能用 JDK 11/17 编译，又能产出兼容 JDK 8 JVM 的字节码

所以"JDK 7 时代"在本仓库实际是"JDK 8 编译目标"——这是个务实的折中。

### 10.2 为什么 CodeBehind 插件被移除？

引用 [Struts 2.3→2.5 迁移指南](https://cwiki.apache.org/confluence/spaces/WW/pages/65868294/Struts+2.3+to+2.5+migration)：

> CodeBehind plugin has been removed in 2.5. Please use the Convention plugin instead.

**原因**：
- **扫描范围难控制**——靠 `actionPackages` init-param 白名单，新人容易漏配导致 Action 被误发现
- **约定不直观**——`<action-name>.jsp` 必须放在 webapp 根目录，与"WEB-INF 下放视图"的现代最佳实践冲突
- **调试困难**——出了问题不知道是约定不匹配还是 Action 写错

**替代品**：Convention 插件（`struts2-convention-plugin`）至今仍是 Struts 7.x 的"约定优于配置"主力，但做了大量改进（注解优于纯约定、包名→namespace 推导更精确）。

### 10.3 时代坐标

| 时间 | 事件 |
|------|------|
| 2011 | Struts 2.3 发布，CodeBehind 插件诞生 |
| 2016 | Struts 2.5 发布，**CodeBehind 插件移除** |
| 2018 | Struts 2.3.37 发布（**2.3 系列 EOL**） |
| 2019 | 2.3 系列停止安全更新 |
| 2026 | Struts 7.5.1 发布（当前主线） |

## 11. 对应学习文档

主线文档中提及本插件/概念的位置：

- [`struts2-learn/00-Struts历史与1→2→7演进.md`](../../../struts2-learn/00-Struts历史与1→2→7演进.md) § 4 "远古时代移除史话"
- [`struts2-learn/15-高级Action特性.md`](../../../struts2-learn/15-高级Action特性.md) § 3 "约定优于配置"演进（CodeBehind → Convention）
- [`struts2-learn/22-插件-Convention.md`](../../../struts2-learn/22-插件-Convention.md) — Convention 插件完全替代 CodeBehind
- [`struts2-learn/40-插件-已弃用与已移除史话.md`](../../../struts2-learn/40-插件-已弃用与已移除史话.md) — CodeBehind 移除详情
- [`struts2-learn/20-面试高频问题汇总.md`](../../../struts2-learn/20-面试高频问题汇总.md) — 面试题"Struts 2.5 移除过哪些插件？"

主线对应 demo：`struts2-demo-parent/demo-21-plugin-convention/`（**Convention 插件**，CodeBehind 的现代替代品）。

## 12. 快速跳转

- 上一个 demo：`struts2-ancient-demo-parent/README.md` 父项目说明
- 下一个 demo：[`ancient-demo-02-jsf`](../ancient-demo-02-jsf/README.md)
- 父项目 README：[`struts2-ancient-demo-parent/README.md`](../README.md)
- 主线对照：[`struts2-demo-parent/demo-21-plugin-convention`](../struts2-demo-parent/demo-21-plugin-convention/README.md)
