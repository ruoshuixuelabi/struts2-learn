# ancient-demo-02: JSF 桥接插件

> **远古版本（Struts 2.3.37）**演示 `struts2-jsf-plugin`：让 Struts 2 Action 返回 `<result type="jsf">` 后，调度到 JSF FacesServlet 渲染 JSF 组件树。本 demo 同时演示在 JSP 中混用 Struts 标签（`<s:property>`）和 JSF 标签（`<h:form>` / `<h:outputText>`）。

---

## 1. 一句话定位

**JSF 桥接插件**（`struts2-jsf-plugin`）是 Struts 2.3 时代为"已有 JSF 项目迁移"设计的胶水：通过 `<result type="jsf">` 把 Struts Action 的执行结果转交给 JSF 的 `FacesServlet`，由 JSF 完成组件树渲染。本 demo 用一个最小 Action + 一个 JSF ManagedBean + 一个混合 JSP 跑通整条桥接链路。

**⚠️ 该插件在 Struts 2.5 已被移除**——JSF 与 Struts 是两个独立的 MVC 框架，桥接反而引入复杂度。

## 2. 学习目标

读完本 demo，你应该能：

- 理解 Struts 2.3 时代"双 MVC 框架共存"的设计尝试（Struts 调度 + JSF 渲染）
- 掌握 `<result type="jsf">` 的工作原理——**只改 ResultType，不复用 JSF 的 managed bean 机制**
- 看懂 `struts.xml` 用 `extends="jsf-default"` 而非 `extends="struts-default"` 的差异
- 理解 JSF 1.x/2.x 时代的 `@ManagedBean` 注解用法（已被 Jakarta Faces 3 移除）
- 复现"Struts 标签 + JSF 标签"在同一个 JSP 中的混合渲染

## 3. 前置依赖

| 项 | 版本/规格 |
|---|---|
| Struts 2 | **2.3.37** |
| JDK | **1.8**（父 POM 写 JDK 7 但子模块实际编 1.8） |
| Servlet API | **javax.servlet 3.1.0** |
| JSF API + Impl | **Mojarra 2.1.29**（`org.glassfish:javax.faces`，因 `javax.faces:jsf-api` 中央仓库不可用） |
| 容器 | **Jetty 9.2.30.v20200428** |
| 关键插件 | `struts2-jsf-plugin:2.3.37` |

> ⚠️ **依赖陷阱**：原计划用 `javax.faces:jsf-api:2.1` + `javax.faces:jsf-impl:2.1`，但这两个坐标**在 Maven Central 不存在**（被 glassfish 仓库独占）。当前 pom 用 `org.glassfish:javax.faces:2.1.29` 单包方案替代（已注释掉 jsf-api / jsf-impl 多包写法）。

## 4. 项目结构

```
ancient-demo-02-jsf/
├── pom.xml                                       # 引入 struts2-jsf-plugin + glassfish jsf
├── src/main/java/com/example/learn/struts2/ancient02/
│   ├── JsfBridgeAction.java                      # Struts Action，承载 Struts→JSF 的转交
│   └── MessageBean.java                          # JSF ManagedBean（@ManagedBean + @RequestScoped）
├── src/main/resources/
│   └── struts.xml                                # extends="jsf-default"（关键！）
├── src/main/webapp/
│   ├── jsf-result.jsp                            # 混合 JSP（Struts 标签 + JSF 标签）
│   └── WEB-INF/
│       └── web.xml                               # Struts Filter + FacesServlet 共存
└── src/test/java/                                # 无测试
```

### 4.1 文件作用逐项

| 文件 | 作用 |
|------|------|
| `JsfBridgeAction.java` | Struts 端的 Action；`execute()` 返回 `SUCCESS`，框架查 `struts.xml` 找对应 result |
| `MessageBean.java` | JSF 端的 `@ManagedBean(name="msg")`；提供 `getText()` 给 JSP 的 `#{msg.text}` |
| `struts.xml` | `extends="jsf-default"` 而非 `struts-default`（引入 `<result-type name="jsf">`） |
| `jsf-result.jsp` | 顶部声明 `f:` `h:` `s:` 三个 taglib；`<f:view>` 包裹 JSF 组件树 |
| `web.xml` | 同时注册 Struts `Filter` + JSF `FacesServlet`（关键，否则 JSF 组件无法渲染） |

## 5. 编译与运行

### 5.1 编译

```bash
mvn -pl ancient-demo-02-jsf -am install -DskipTests
```

### 5.2 运行

```bash
mvn -pl ancient-demo-02-jsf jetty:run
```

Jetty 9 启动较慢；看到 `Started ServerConnector@...` 后即可访问。

### 5.3 访问 URL

| URL | 触发路径 |
|-----|----------|
| http://localhost:8080/ancient-demo-02-jsf/jsfBridge.action | Struts 路由 → `JsfBridgeAction.execute()` → `<result type="jsf">` → FacesServlet → `/jsf-result.jsp` |

### 5.4 预期输出

页面会同时显示：

- Struts 标签输出："JSF 桥接调用成功（Struts 2 Action -> JSF FacesContext）"（来自 Action 字段）
- JSF ManagedBean 输出："来自 JSF ManagedBean (Mojarra 2.1.29)"（来自 `#{msg.text}`）

如果只看到 Struts 部分、看不到 JSF 部分，说明 `FacesServlet` 没启动或 taglib URI 错了。

## 6. 核心机制讲解

### 6.1 三层架构：Struts 调度 → JSF 渲染

本 demo 是经典的"Struts + JSF 混合"架构：

```
浏览器 GET /jsfBridge.action
    ↓
StrutsPrepareAndExecuteFilter（Filter，匹配 /*）
    ↓ 路由到 JsfBridgeAction
Action.execute() → return "success"
    ↓ 查 struts.xml 找到 <result type="jsf">
JSF ResultType 实现 → 内部 forward 到 /jsf-result.jsp
    ↓ 此时 JSF 的 Lifecycle 也接管了
FacesServlet（Servlet，匹配 *.jsf）已经在容器里加载
    ↓ 处理 <f:view> / <h:form> / <h:outputText>
返回渲染后的 HTML
```

**关键点**：`<result type="jsf">` **不是**把请求转给 FacesServlet 的 URL（不是 redirect），而是直接 forward 到 JSP，由 JSP 内的 JSF 标签触发 FacesServlet 的生命周期。

### 6.2 关键代码逐文件解析

#### 6.2.1 `struts.xml` 的 `jsf-default` 包

```xml
<package name="ancient02" namespace="/" extends="jsf-default">
    <action name="jsfBridge" class="...JsfBridgeAction">
        <result type="jsf">/jsf-result.jsp</result>
    </action>
</package>
```

`jsf-default` 是 jsf-plugin 在 `struts-default.xml` 基础上**额外注册了 `<result-type name="jsf">`**。如果用 `struts-default`，`<result type="jsf">` 会报"no result type defined"。

#### 6.2.2 `JsfBridgeAction.java` 的 Struts 端

```java
import com.opensymphony.xwork2.ActionSupport;

public class JsfBridgeAction extends ActionSupport {
    private String jsfOutcome;
    public String execute() {
        jsfOutcome = "JSF 桥接调用成功（Struts 2 Action -> JSF FacesContext）";
        return SUCCESS;
    }
    public String getJsfOutcome() { return jsfOutcome; }
}
```

Struts 端只负责**业务逻辑 + 数据准备**，渲染交给 JSF。注意 `jsfOutcome` 字段通过 getter 暴露给 OGNL，JSF 的 JSP 里用 `<s:property value="jsfOutcome"/>` 读取。

#### 6.2.3 `MessageBean.java` 的 JSF 端

```java
import javax.faces.bean.ManagedBean;
import javax.faces.bean.RequestScoped;

@ManagedBean(name = "msg")
@RequestScoped
public class MessageBean {
    public String getText() {
        return "来自 JSF ManagedBean (Mojarra 2.1.29)";
    }
}
```

**注意**：这个 `@ManagedBean` 是 **JSF 2.x 的注解**，来自 `javax.faces.bean` 包（**不是** Jakarta EE 的 CDI `Named`）。JSF 3（Jakarta Faces）已经把它移除，改用 CDI `@Named`。

JSP 中通过 `#{msg.text}` 引用——这是 JSF 的 EL 表达式（**不是** JSP 的 EL，语法相似但由 JSF 处理）。

#### 6.2.4 `jsf-result.jsp` 的混合渲染

```jsp
<%@ taglib prefix="f" uri="http://java.sun.com/jsf/core" %>
<%@ taglib prefix="h" uri="http://java.sun.com/jsf/html" %>
<%@ taglib prefix="s" uri="/struts-tags" %>

<f:view>
    <h:form>
        <h3><h:outputText value="JSF 组件渲染成功"/></h3>
        <p>Struts Action 的字段：<s:property value="jsfOutcome"/></p>
        <p>JSF ManagedBean 的字段：<h:outputText value="#{msg.text}"/></p>
    </h:form>
</f:view>
```

- **`<f:view>`**：JSF 组件树的根节点，触发 FacesServlet 生命周期
- **`<h:form>` / `<h:outputText>`**：JSF HTML 组件，渲染时会生成带 JSF 状态管理的 HTML（隐藏字段 `_jsf_state`）
- **`<s:property>`**：Struts 标签，走 OGNL/ValueStack 读取 Action 字段

**三种 EL 共存**：`${...}`（JSP EL）、`#{...}`（JSF EL）、`%{...}`（Struts OGNL）。

#### 6.2.5 `web.xml` 的双 Servlet 注册

```xml
<!-- Struts Filter -->
<filter>
    <filter-class>org.apache.struts2.dispatcher.ng.filter.StrutsPrepareAndExecuteFilter</filter-class>
</filter>
<filter-mapping>
    <url-pattern>/*</url-pattern>
</filter-mapping>

<!-- JSF FacesServlet -->
<servlet>
    <servlet-class>javax.faces.webapp.FacesServlet</servlet-class>
    <load-on-startup>1</load-on-startup>
</servlet>
<servlet-mapping>
    <url-pattern>*.jsf</url-pattern>
</servlet-mapping>
```

**两个入口共存**：
- Struts Filter 拦截 `*.action`（约定）
- FacesServlet 拦截 `*.jsf`（JSF 页面直接访问用）

**本 demo 实际上 FacesServlet 没被触发**——因为 Struts Filter 拦截了 `/*`，forward 内部不重新走 FacesServlet 的 URL pattern。JSF 组件能渲染是因为 `<f:view>` 标签**手动调用了 FacesContext**，不走 Servlet 路由。

## 7. 与主线 Struts 7.5.1 的关键差异

### 7.1 jsf-plugin 已移除

Struts 7.5.1 **不再提供 JSF 桥接**——主线对 JSF 的态度是"用 JSF 就走纯 JSF 路线，不要混"。

### 7.2 `javax.faces.bean.*` 已迁移

JSF 2.x 的 `@ManagedBean` 在 Jakarta Faces 3 改成 CDI `@Named`：

```java
// 远古（Struts 2.3 + JSF 2.1）
import javax.faces.bean.ManagedBean;
import javax.faces.bean.RequestScoped;

@ManagedBean(name = "msg")
@RequestScoped
public class MessageBean { ... }

// 现代（Jakarta Faces 3+）
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;

@Named("msg")
@RequestScoped
public class MessageBean { ... }
```

### 7.3 包名 / Filter / DTD / Servlet API / Jetty

与 `ancient-demo-01-codebehind` 完全一致——`xwork2` → `struts2`、`.ng.` 段移除、DTD 2.3 → 6.0、`javax` → `jakarta`、Jetty 9 → 12。详见 [`ancient-demo-01-codebehind/README.md` §7](../ancient-demo-01-codebehind/README.md)。

## 8. 测试验证

**无单元测试**（StrutsTestCase 在 Jetty 9 下初始化失败）。验证靠 `curl`：

```bash
mvn -pl ancient-demo-02-jsf jetty:run &
sleep 10
curl -i http://localhost:8080/ancient-demo-02-jsf/jsfBridge.action
```

预期 HTTP 200 + HTML 含 "JSF 桥接调用成功" 和 "来自 JSF ManagedBean"。

## 9. 常见问题

### 9.1 启动报 `java.lang.ClassNotFoundException: javax.faces...`

JSF 依赖没下载到。检查 pom 是否引入了 `org.glassfish:javax.faces:2.1.29`，不要用 `javax.faces:jsf-api`。

### 9.2 页面只显示 Struts 部分，JSF 部分空白

**最常见**：`<f:view>` 标签缺失。JSF 组件树必须有 `<f:view>` 根节点，否则组件不会渲染。

**次常见**：taglib URI 写错。`http://java.sun.com/jsf/core` 和 `http://java.sun.com/jsf/html` 是 JSF 1.x/2.x 的 URI，不是 `https://jakarta.ee/jsf/*`（那是 Jakarta Faces）。

### 9.3 启动报 `FacesServlet not found`

`javax.faces.webapp.FacesServlet` 不在 classpath。本 demo 已经引入 Mojarra 2.1.29，应该自带这个类。

### 9.4 Mojarra 与 Struts 的 classloader 冲突

罕见但存在。如果报 `IllegalAccessError`，需要在 Jetty 配置 webapp classloader 优先级。

## 10. 历史背景

### 10.1 为什么 JSF 桥接插件被移除？

引用 Struts 2.5 发布说明：

> The jsf-plugin has been removed. JSF and Struts are both MVC frameworks; integrating them creates more problems than it solves.

**核心矛盾**：
- **JSF 是组件驱动的 MVC**——每次请求重建组件树，有状态（`_jsf_state` 隐藏字段）
- **Struts 2 是请求驱动的 MVC**——每次请求一个新 Action，无状态
- **混合后**：请求先被 Struts 接管（生成 Action），再转给 JSF（重建组件树），两次状态管理互相干扰

### 10.2 现代替代方案

如果项目必须同时用 Struts 和 JSF：
- **方案 A**：完全分离——`/app/*` 走 Struts，`/admin/*` 走 JSF，两个 webapp 各自部署
- **方案 B**：迁移到 Spring MVC + Thymeleaf（已经是 Spring Boot 默认栈）
- **方案 C**：如果一定要 JSF 组件，用 JoinFaces（`org.joinfaces:joinfaces-starter`）桥接 Spring Boot + JSF

## 11. 对应学习文档

- [`struts2-learn/00-Struts历史与1→2→7演进.md`](../../../struts2-learn/00-Struts历史与1→2→7演进.md) — JSF 在 Struts 2.5 移除的来龙去脉
- [`struts2-learn/15-高级Action特性.md`](../../../struts2-learn/15-高级Action特性.md) § 4 "Action 桥接其他框架的陷阱"
- [`struts2-learn/40-插件-已弃用与已移除史话.md`](../../../struts2-learn/40-插件-已弃用与已移除史话.md) — jsf-plugin 移除详情
- [`struts2-learn/42-AJAX集成.md`](../../../struts2-learn/42-AJAX集成.md) — 现代 Struts 处理 AJAX 的方式（JSON 插件替代 JSF 的局部刷新）

主线无对应 demo（JSF 桥接已移除）。

## 12. 快速跳转

- 上一个 demo：[`ancient-demo-01-codebehind`](../ancient-demo-01-codebehind/README.md)
- 下一个 demo：[`ancient-demo-03-sitegraph`](../ancient-demo-03-sitegraph/README.md)
- 父项目 README：[`struts2-ancient-demo-parent/README.md`](../README.md)
