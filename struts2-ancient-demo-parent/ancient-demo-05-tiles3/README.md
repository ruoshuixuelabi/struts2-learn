# ancient-demo-05: Tiles 3 布局插件

> **远古版本（Struts 2.3.37）**演示 `struts2-tiles3-plugin`：用 Apache Tiles 3 做页面组合布局——`layout.jsp` 定义页面骨架（header / body / footer），业务 JSP 只提供"body"片段，框架负责拼装。本 demo 演示最经典的"基础布局 + 继承式覆盖"模式。

---

## 1. 一句话定位

**Tiles 3 插件**（`struts2-tiles3-plugin`）把 Apache Tiles 3 模板引擎集成到 Struts 2：用 `<result type="tiles">home</result>` 让 Action 返回"页面定义名"（如 `home`），Tiles 框架根据 `tiles.xml` 把布局 JSP + body JSP 拼装成最终页面。本 demo 用"基础布局 + 派生定义"的模式演示模板继承。

**⚠️ 该插件在 Struts 2.5 已被移除（合并到 tiles-plugin）**——主线改用 `struts2-tiles-plugin`（不带数字 3）集成 Apache Tiles 3.x。

## 2. 学习目标

读完本 demo，你应该能：

- 理解 Struts 2.3 时代"模板组合"理念——页面骨架与内容分离
- 掌握 `<result type="tiles">` 与 `<result>/jsp.jsp</result>` 的等价关系
- 看懂 `tiles.xml` 的 `<definition>` 继承机制（`extends="baseLayout"`）
- 理解 Tiles 监听器（`CompleteAutoloadTilesListener`）的运行时配置加载作用
- 复现"layout.jsp + body 片段"的经典企业级页面结构

## 3. 前置依赖

| 项 | 版本/规格 |
|---|---|
| Struts 2 | **2.3.37** |
| Apache Tiles | **3.0.8**（`tiles-core` + `tiles-jsp` + `tiles-servlet`） |
| JDK | **1.8** |
| Servlet API | **javax.servlet 3.1.0** |
| 容器 | **Jetty 9.2.30.v20200428** |
| 关键插件 | `struts2-tiles3-plugin:2.3.37` |
| 测试 | JUnit 4.12（无测试代码） |

> **注意**：artifactId 是 `struts2-tiles3-plugin`（**带 3**），对应 Tiles 3.x。Struts 2.5 起改名为 `struts2-tiles-plugin`（兼容 Tiles 3.x，但去掉了 3）。

## 4. 项目结构

```
ancient-demo-05-tiles3/
├── pom.xml                                       # 引入 tiles3-plugin + tiles-* 三个核心 jar
├── src/main/java/com/example/learn/struts2/ancient05/
│   └── LayoutAction.java                         # 简单 Action，提供 title 字段
├── src/main/resources/
│   └── struts.xml                                # extends="tiles-default"
├── src/main/webapp/
│   ├── layout.jsp                                # 布局骨架（title + body 占位）
│   ├── home-body.jsp                             # home 的 body 片段
│   └── WEB-INF/
│       ├── tiles.xml                             # Tiles 定义（baseLayout + home）
│       └── web.xml                               # 注册 Tiles 监听器
└── src/test/java/                                # 无测试
```

### 4.1 文件作用逐项

| 文件 | 作用 |
|------|------|
| `LayoutAction.java` | Action；提供 `title` 字段（实际未在 tiles 用，只是演示 Action 可带数据） |
| `struts.xml` | `extends="tiles-default"`（含 `<result-type name="tiles">`） |
| `tiles.xml` | 定义 `baseLayout` 基础布局 + `home` 派生定义（覆盖 body 内容） |
| `layout.jsp` | 模板骨架：`<tiles:insertAttribute name="title"/>` + `<tiles:insertAttribute name="body"/>` |
| `home-body.jsp` | 只有片段内容（`<h3>` + `<p>`），无完整 HTML 结构 |
| `web.xml` | 注册 `CompleteAutoloadTilesListener`，运行时加载 `tiles.xml` |

## 5. 编译与运行

### 5.1 编译

```bash
mvn -pl ancient-demo-05-tiles3 -am install -DskipTests
```

### 5.2 运行

```bash
mvn -pl ancient-demo-05-tiles3 jetty:run
```

### 5.3 访问 URL

| URL | 触发路径 |
|-----|----------|
| http://localhost:8080/ancient-demo-05-tiles3/home.action | Struts 路由 → `LayoutAction.execute()` → `<result type="tiles">home</result>` → Tiles 拼装 `home` 定义 → 渲染 |

### 5.4 预期输出

```html
<head><title>Tiles 3 Home</title></head>
<body>
<div style="border:2px solid #333;padding:10px;margin:10px">
    <h3>正文：来自 home-body.jsp</h3>
    <p>这个文件本身没有完整 HTML 结构，它作为 body 属性被 layout.jsp 拼装。</p>
</div>
<p style="color:gray">页面框架来自 layout.jsp —— Tiles 布局生效的标志</p>
</body>
```

页面有**完整的 HTML 结构**（虽然只看到 fragment），说明 `home-body.jsp` 被 `layout.jsp` 包裹渲染了。

## 6. 核心机制讲解

### 6.1 Tiles 的"模板继承"机制

本 demo 的 `tiles.xml` 演示了 Tiles 最核心的能力——**定义继承**：

```xml
<definition name="baseLayout" template="/layout.jsp">
    <put-attribute name="title" value="默认标题"/>
    <put-attribute name="body" value="/blank.jsp"/>
</definition>

<definition name="home" extends="baseLayout">
    <put-attribute name="title" value="Tiles 3 Home"/>
    <put-attribute name="body" value="/home-body.jsp"/>
</definition>
```

**机制**：

1. `baseLayout` 定义了一个"基础布局"：模板是 `layout.jsp`，title 和 body 都有占位符（用 `value` 给默认值）
2. `home` 用 `extends="baseLayout"` 继承，然后**只覆盖自己关心的属性**（title 和 body）
3. 渲染 `home` 时，Tiles 框架先合并父定义 + 子定义的属性，再用合并后的属性渲染 `layout.jsp`
4. `layout.jsp` 用 `<tiles:insertAttribute name="..."/>` 读取属性值

**类比前端框架**：相当于 Thymeleaf 的 `th:fragment` + `th:replace`，或者 Vue 的 `<slot>` 机制。

### 6.2 关键代码逐文件解析

#### 6.2.1 `struts.xml` 的 `tiles-default` 包

```xml
<package name="ancient05" namespace="/" extends="tiles-default">
    <action name="home" class="...LayoutAction">
        <result type="tiles">home</result>
    </action>
</package>
```

`tiles-default` 在 `struts-default.xml` 基础上**额外注册了 `<result-type name="tiles">`**（Tiles 3 实现类）。`<result type="tiles">home</result>` 中的 `home` 是 Tiles 定义名（**不是** JSP 路径）。

#### 6.2.2 `tiles.xml` 的 DTD 和定义

```xml
<!DOCTYPE tiles-definitions PUBLIC
        "-//Apache Software Foundation//DTD Tiles Configuration 3.0//EN"
        "http://tiles.apache.org/dtds/tiles-config_3_0.dtd">
```

DTD 是 Tiles 3 自己的，**不是** Struts 的 DTD。

#### 6.2.3 `layout.jsp` 的模板骨架

```jsp
<%@ taglib prefix="tiles" uri="http://tiles.apache.org/tags-tiles"%>
<html>
<head><title><tiles:insertAttribute name="title"/></title></head>
<body>
<div style="border:2px solid #333;padding:10px;margin:10px">
    <tiles:insertAttribute name="body"/>
</div>
<p style="color:gray">页面框架来自 layout.jsp —— Tiles 布局生效的标志</p>
</body>
</html>
```

`<tiles:insertAttribute name="...">` 是 Tiles JSP 标签，**等价于 Thymeleaf 的 `th:replace`**——运行时用对应属性的值替换占位符。

#### 6.2.4 `home-body.jsp` 的"纯片段"

```jsp
<h3>正文：来自 home-body.jsp</h3>
<p>这个文件本身没有完整 HTML 结构，它作为 body 属性被 layout.jsp 拼装。</p>
```

注意这个 JSP **没有 `<html>` `<head>` `<body>`**——它是被 layout.jsp 嵌入的"片段"，不是独立页面。

#### 6.2.5 `web.xml` 的 Tiles 监听器

```xml
<listener>
    <listener-class>org.apache.tiles.extras.complete.CompleteAutoloadTilesListener</listener-class>
</listener>
```

`CompleteAutoloadTilesListener` 是 Tiles 3 的"自动加载 + 完整模式"监听器：

- **自动加载**：启动时扫描 classpath 下的 `tiles.xml`（也支持 `tiles-definitions.xml`）
- **完整模式**：除了基础定义还支持 EL 表达式、Wildcard 匹配等高级特性

**没这个监听器**，`tiles.xml` 不会被加载，`<result type="tiles">` 会报"definition not found"。

### 6.3 Action 与 Tiles 的数据传递

`LayoutAction` 提供 `title` 字段：

```java
public class LayoutAction extends ActionSupport {
    private String title = "Tiles 3 Layout";
    public String getTitle() { return title; }
}
```

但**这个 title 在本 demo 没用上**——tiles.xml 直接把 title 写死了（`value="Tiles 3 Home"`）。

**生产用法**：Action 的字段通过 OGNL 暴露给 Tiles 定义，让每个页面有不同的 title：

```xml
<put-attribute name="title" value="${title}"/>  <!-- 从 Action 取值 -->
```

这需要 tiles.xml 启用 EL 解析。Struts 2.5+ 的 tiles-plugin 默认支持。

## 7. 与主线 Struts 7.5.1 的关键差异

### 7.1 artifactId 改名：`struts2-tiles3-plugin` → `struts2-tiles-plugin`

```xml
<!-- 远古（Struts 2.3） -->
<dependency>
    <groupId>org.apache.struts</groupId>
    <artifactId>struts2-tiles3-plugin</artifactId>
    <version>2.3.37</version>
</dependency>

<!-- 主线（Struts 7.3） -->
<dependency>
    <groupId>org.apache.struts</groupId>
    <artifactId>struts2-tiles-plugin</artifactId>
    <version>7.5.1</version>
</dependency>
```

**为什么改名**：Struts 2.5 时 Tiles 3 已经是唯一支持的 Tiles 版本，所以"3"后缀冗余，移除。

### 7.2 Apache Tiles 主线推荐 3.x

主线 Struts 7.5.1 仍集成 Apache Tiles 3.x（**不是** 4.x）——Tiles 4 与 JSP/Servlet 生态兼容性有问题，社区共识是停留在 3.x。

主线对应 demo：[`struts2-demo-parent/demo-29-plugin-tiles/`](../struts2-demo-parent/demo-29-plugin-tiles/README.md)（用主线命名）。

### 7.3 其他差异（与 ancient-demo-01 一致）

`xwork2` → `struts2`、`.ng.` 段移除、DTD 2.3 → 6.0、`javax` → `jakarta`、Jetty 9 → 12。详见 [`ancient-demo-01-codebehind/README.md` §7](../ancient-demo-01-codebehind/README.md)。

## 8. 测试验证

**无单元测试**。验证靠 `curl`：

```bash
mvn -pl ancient-demo-05-tiles3 jetty:run &
sleep 10

curl -s http://localhost:8080/ancient-demo-05-tiles3/home.action | grep -E "Tiles 3 Home|home-body"
# 预期看到两行：title 和 body 都来自 Tiles 渲染
```

## 9. 常见问题

### 9.1 启动报 `TilesException: definition 'home' not found`

**原因 1**：`tiles.xml` 没被加载——检查 `web.xml` 是否有 `CompleteAutoloadTilesListener`。
**原因 2**：`tiles.xml` 路径不对——必须放在 classpath 根目录或 `/WEB-INF/` 下。
**原因 3**：DTD 写错——必须是 `tiles-config_3_0.dtd`，不是 `tiles-config_2_0.dtd`（Tiles 2 时代的）。

### 9.2 页面只显示 layout.jsp 内容，body 是空

`<put-attribute name="body">` 指向的 JSP 路径错了，或者文件不存在。本 demo 的 `home-body.jsp` 在 webapp 根目录，必须用 `/home-body.jsp`（**带前导斜杠**）作为路径。

### 9.3 `<tiles:insertAttribute>` 不渲染

taglib URI 写错。必须是 `http://tiles.apache.org/tags-tiles`，**不是** `http://struts.apache.org/tags-tiles`（那是 Struts 的）。

### 9.4 Tiles 3 与 Struts 2.5+ 的 EL 表达式兼容

主线用 `${title}` 取 Action 字段时，必须确保 tiles.xml 中 `<put-attribute>` 的 `value` 用 EL 解析。Struts 2.5+ 默认开启。

## 10. 历史背景

### 10.1 为什么 Tiles 在 Struts 生态里重要？

Tiles 是 **Java EE 时代最经典的"模板组合"框架**，比 JSP 的 `<jsp:include>` 强大：

- **配置化**：布局 + 片段用 XML 定义，**不用嵌 Java 代码**
- **继承**：父定义 → 子定义，避免重复
- **可复用**：同一个 layout 可以被 100 个页面共享

### 10.2 现代替代方案

| 需求 | 远古方案 | 现代方案 |
|------|----------|----------|
| 模板组合 | Apache Tiles | Thymeleaf `th:fragment` / `th:replace` |
| 布局继承 | Tiles `<definition extends>` | Thymeleaf 继承布局 |
| 热加载 | Tiles autoload | Thymeleaf 自然模式（不需要重启） |
| 装饰器 | Tiles `<put-attribute>` | Spring MVC `interceptor` + Sitemesh |

**主线推荐**：如果新项目用 Spring Boot，几乎没人再用 Tiles——Thymeleaf 是事实标准。但维护老 Struts 2 项目时，Tiles 仍是首选布局方案。

## 11. 对应学习文档

- [`struts2-learn/00-Struts历史与1→2→7演进.md`](../../../struts2-learn/00-Struts历史与1→2→7演进.md)
- [`struts2-learn/13-结果类型ResultType.md`](../../../struts2-learn/13-结果类型ResultType.md) § 6 "tiles result type"
- [`struts2-learn/31-插件-Tiles.md`](../../../struts2-learn/31-插件-Tiles.md) — 主线 Tiles 插件详解
- [`struts2-learn/40-插件-已弃用与已移除史话.md`](../../../struts2-learn/40-插件-已弃用与已移除史话.md) — `tiles3-plugin` → `tiles-plugin` 改名

主线对应 demo：[`struts2-demo-parent/demo-29-plugin-tiles/`](../struts2-demo-parent/demo-29-plugin-tiles/README.md)

## 12. 快速跳转

- 上一个 demo：[`ancient-demo-04-struts1-plugin`](../ancient-demo-04-struts1-plugin/README.md)
- 下一个 demo：[`ancient-demo-06-java8-support`](../ancient-demo-06-java8-support/README.md)
- 父项目 README：[`struts2-ancient-demo-parent/README.md`](../README.md)
- 主线对照：[`struts2-demo-parent/demo-29-plugin-tiles/`](../struts2-demo-parent/demo-29-plugin-tiles/README.md)
