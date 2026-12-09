# struts1-demo-01: Struts 1 Hello World

> **Struts 1.3.10**（2000-2013 EOL）演示 Struts 1 最经典的"ActionServlet + Action + ActionForm + struts-config.xml"四件套。本 demo 用一个最小的表单提交场景（输入名字 → 打招呼）跑通整条链路。

---

## 1. 一句话定位

**Struts 1 Hello World** 演示 2000 年代最主流的 Java Web 模式：**ActionServlet（Servlet 入口）→ Action（业务）→ ActionForm（表单数据）→ JSP（视图）**。所有配置集中在 `struts-config.xml`，没有 XML 就跑不起来——这是和 Struts 2 "零 XML"哲学的根本差异。

**⚠️ Struts 1 已于 2013 年停止维护**——本 demo 仅用于**历史对照**，帮助理解：
- 为什么 Struts 2 要用 POJO Action 替代 extends Action
- 为什么 Struts 2 要用 Action 属性替代 ActionForm Bean
- 为什么 Struts 2 用 Filter 替代 Servlet

## 2. 学习目标

读完本 demo，你应该能：

- 理解 Struts 1 的**MVC 1.0 模式**（Model 2 架构）
- 掌握 `struts-config.xml` 三大组件：`form-beans` / `action-mappings` / `message-resources`
- 看懂 `web.xml` 注册 ActionServlet 的标准方式（**Servlet**，不是 Filter）
- 理解 Struts 1 的 `Action.execute(mapping, form, request, response)` 四参数签名
- 对比 Struts 1 vs Struts 2 vs Spring MVC 的入口与 Action 形态

## 3. 前置依赖

| 项 | 版本/规格 |
|---|---|
| Struts | **1.3.10**（最后一个 Struts 1.x 版本） |
| JDK | **1.8**（实际编译目标，原始支持 JDK 5/6） |
| Servlet API | **javax.servlet 2.5** |
| 容器 | **Jetty 9.2.30.v20200428** |
| 关键依赖 | `org.apache.struts:struts-core:1.3.10` + `org.apache.struts:struts-taglib:1.3.10` |
| Servlet 规范包 | **`org.jboss.spec.javax.servlet:jboss-servlet-api_2.5_spec:1.0.1.Final`**（**重要**：因为 `javax.servlet:servlet-api` 在 Maven Central 不存在） |
| 测试 | JUnit 4.12 |

> **关键依赖陷阱**：javax.servlet:servlet-api 的 2.4/2.5 版本**从未发布到 Maven 中央仓库**（Sun 时代授权问题）。本 demo 用 JBoss 提供的规范包代替，需要在 `pom.xml` 的 `<repositories>` 加 JBoss 仓库。父 POM 已经加好。

## 4. 项目结构

```
struts1-demo-01-helloworld/
├── pom.xml
├── src/main/java/com/example/learn/struts1/demo01/
│   ├── HelloAction.java                           # 继承 org.apache.struts.action.Action
│   └── HelloForm.java                            # 继承 org.apache.struts.action.ActionForm
├── src/main/resources/
│   └── (无 struts-config.xml——在 webapp/WEB-INF/)
├── src/main/webapp/
│   ├── hello.jsp                                 # 表单输入页
│   ├── success.jsp                               # 提交成功页
│   └── WEB-INF/
│       ├── struts-config.xml                     # Struts 1 配置（注意 struts-config 不是 struts.xml）
│       └── web.xml                               # 注册 ActionServlet（不是 Filter）
└── src/test/java/.../demo01/
    └── HelloActionTest.java                      # 简单单元测试
```

### 4.1 文件作用逐项

| 文件 | 作用 |
|------|------|
| `HelloAction.java` | 业务 Action；**继承** `org.apache.struts.action.Action`；`execute()` 接收 4 个参数 |
| `HelloForm.java` | 表单 Bean；**继承** `ActionForm`；提供 `name` 字段的 getter/setter |
| `struts-config.xml` | Struts 1 配置核心：声明 form-bean + action-mapping |
| `web.xml` | 注册 ActionServlet（**Servlet** 而非 Filter）；URL 模式 `*.do` |
| `hello.jsp` | 表单页：用 `<html:form>` 标签提交到 `/hello.do` |
| `success.jsp` | 成功页：显示 `${greeting}` |
| `HelloActionTest.java` | 简单单元测试（只测 HelloForm 的 setter，不测 Struts runtime） |

## 5. 编译与运行

### 5.1 编译

```bash
# 在 struts1 父项目根目录 struts2/demos/struts1-demo-parent/
mvn -pl struts1-demo-01-helloworld -am install -DskipTests
```

> ⚠️ **首次编译可能慢**：父 POM 加了 JBoss 仓库，需要从 jboss.org 下载 Servlet 2.5 规范包。

### 5.2 运行（嵌入式 Jetty 9）

```bash
cd struts2/demos/struts1-demo-parent/struts1-demo-01-helloworld
mvn jetty:run
```

看到 `Started ServerConnector@...` 即可访问。

### 5.3 访问 URL

| URL | 说明 |
|-----|------|
| http://localhost:8080/struts1-demo-01-helloworld/hello.do | 触发 Struts 1 路由（注意 `.do` 后缀，不是 `.action`） |
| http://localhost:8080/struts1-demo-01-helloworld/hello.jsp | 直接访问表单页（不经过 Struts） |

### 5.4 启动输出示例

```
[INFO] --- jetty-maven-plugin:9.2.30.v20200428:run (default-cli) @ struts1-demo-01-helloworld ---
[INFO] Configuring Jetty for project: struts1-demo-01-helloworld
[INFO] Context path = /struts1-demo-01-helloworld
[INFO] Webapp directory = ...
[INFO] ActionServlet initialized with config: /WEB-INF/struts-config.xml
[INFO] Started ServerConnector@5b46476e{HTTP/1.1,[http/1.1]}{0.0.0.0:8080}
```

## 6. 核心机制讲解

### 6.1 Struts 1 的请求生命周期

```
浏览器 GET /hello.do
    ↓ 匹配 web.xml 的 <url-pattern>*.do</url-pattern>
ActionServlet（Servlet 而非 Filter）
    ↓ 读 struts-config.xml（init-param）
    ↓ 查 <action-mappings> 找到 path="/hello"
创建 HelloForm 实例 → 填充请求参数 → 调用 HelloAction.execute(mapping, form, request, response)
    ↓ Action 内部调用 mapping.findForward("success")
返回 "/success.jsp"
    ↓ forward 到 JSP
success.jsp 渲染 → 返回 HTML
```

**与 Struts 2 的差异**：

| 维度 | Struts 1 | Struts 2 |
|------|----------|----------|
| 入口 | **Servlet** (ActionServlet) | **Filter** (StrutsPrepareAndExecuteFilter) |
| Action 必须继承 | `Action`（抽象类） | POJO（可选 `ActionSupport`） |
| execute 签名 | `execute(mapping, form, request, response)` 4 参数 | `execute()` 0 参数（request 通过 ActionContext 拿） |
| 表单数据 | **ActionForm Bean**（独立类） | **Action 字段**（直接 setter 注入） |
| URL 后缀 | `.do` | `.action`（可改） |
| 配置文件 | `struts-config.xml` | `struts.xml`（+ annotation 时代可选） |
| 拦截器 | 无原生（只能继承 RequestProcessor） | 一等公民（Interceptor 接口） |

### 6.2 关键代码逐文件解析

#### 6.2.1 `HelloAction.java` 的 4 参数 execute

```java
public class HelloAction extends Action {
    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm form,
                                 HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        HelloForm helloForm = (HelloForm) form;  // 强转为具体 Form
        String greeting = "Hello, " + helloForm.getName() + "! (from Struts 1.3.10)";
        request.setAttribute("greeting", greeting);  // 塞 request 属性给 JSP
        return mapping.findForward("success");      // 返回 forward 名字
    }
}
```

**3 个关键点**：

1. **必须 `extends Action`**——Struts 1 没有 POJO Action 概念
2. **execute 必须 throws Exception**——与 Struts 2 的 `throws Exception` 推荐一致
3. **`mapping.findForward("success")`**——forward 名字 "success" 在 struts-config.xml 里定义（`<forward name="success" path="/success.jsp"/>`），**不是**直接返回路径字符串

#### 6.2.2 `HelloForm.java` 的 ActionForm

```java
public class HelloForm extends ActionForm {
    private String name;
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
```

**关键**：Struts 1 的表单数据**通过独立的 ActionForm Bean 传递**，不是 Action 的字段。

**对比 Struts 2**：

```java
// Struts 2 的等价写法
public class HelloAction {
    private String name;  // 直接是 Action 字段
    public void setName(String name) { this.name = name; }
    public String execute() { return SUCCESS; }
}
```

Struts 2 的设计哲学：**表单数据就是 Action 的属性**，**少一个类**。

#### 6.2.3 `struts-config.xml` 的三大组件

```xml
<struts-config>
    <!-- 1. form-beans：声明所有 ActionForm Bean -->
    <form-beans>
        <form-bean name="helloForm" type="...HelloForm"/>
    </form-beans>

    <!-- 2. action-mappings：URL → Action 映射 -->
    <action-mappings>
        <action path="/hello"
                type="...HelloAction"
                name="helloForm"           <!-- 引用上面的 form-bean -->
                scope="request"
                input="/hello.jsp">        <!-- 校验失败时返回 -->
            <forward name="success" path="/success.jsp"/>
        </action>
    </action-mappings>

    <!-- 3. message-resources（可选）：国际化资源文件 -->
    <!-- <message-resources parameter="ApplicationResources"/> -->
</struts-config>
```

**三个组件**：

1. **`<form-beans>`**：声明 ActionForm 类（**Struts 2 不需要**）
2. **`<action-mappings>`**：URL → Action 映射 + 关联 Form + 声明 forward
3. **`<message-resources>`**：i18n 资源文件（Struts 2 用 `struts.properties` + `global.properties`）

**配置文件命名注意**：Struts 1 是 `struts-config.xml`（**带 config**），Struts 2 是 `struts.xml`（**不带**）——**这是最容易混淆的命名差异**。

#### 6.2.4 `web.xml` 的 ActionServlet 注册

```xml
<servlet>
    <servlet-name>action</servlet-name>
    <servlet-class>org.apache.struts.action.ActionServlet</servlet-class>
    <init-param>
        <param-name>config</param-name>
        <param-value>/WEB-INF/struts-config.xml</param-value>
    </init-param>
    <load-on-startup>1</load-on-startup>
</servlet>
<servlet-mapping>
    <servlet-name>action</servlet-name>
    <url-pattern>*.do</url-pattern>
</servlet-mapping>
```

**与 Struts 2 的差异**：

| 维度 | Struts 1 | Struts 2 |
|------|----------|----------|
| 类型 | `<servlet>` | `<filter>` |
| 类名 | `ActionServlet` | `StrutsPrepareAndExecuteFilter` |
| URL 模式 | `*.do` | `/*`（拦截所有） |
| 配置参数 | `<init-param>config</init-param>` | `<init-param>actionPackages</init-param>` |

#### 6.2.5 `hello.jsp` 的 html:form 标签

```jsp
<%@ taglib uri="http://struts.apache.org/tags-html" prefix="html" %>
<html:form action="/hello">
    Name: <html:text property="name"/>
    <html:submit value="Greet"/>
</html:form>
```

**html 标签库**是 Struts 1 时代的事实标准：

- `<html:form action="/hello">` 自动生成 `<form action="hello.do" method="post">`
- `<html:text property="name"/>` 自动绑定到 `HelloForm.name` 字段
- **服务器端渲染**——必须服务端跑 JSP 才能渲染表单

**对比 Struts 2**：

```jsp
<%@ taglib prefix="s" uri="/struts-tags" %>
<s:form action="/hello">
    <s:textfield name="name"/>
    <s:submit value="Greet"/>
</s:form>
```

API 类似，但 Struts 2 的 `<s:form>` 默认 namespace 是 `/`，且 Action 用 `.action` 后缀。

## 7. 与主线 Struts 7.5.1 的关键差异

### 7.1 框架换代：Struts 1 → 2 → 6 → 7

| 维度 | Struts 1.3.10 | Struts 2.3.37 | Struts 7.5.1 |
|------|---------------|---------------|--------------|
| 入口类型 | **Servlet** | **Filter** | **Filter** |
| 入口类 | `ActionServlet` | `StrutsPrepareAndExecuteFilter`（带 `.ng`） | `StrutsPrepareAndExecuteFilter`（无 `.ng`） |
| Action 基类 | `extends Action`（抽象类） | `extends ActionSupport` 或 POJO | `extends ActionSupport` 或 POJO |
| Action execute 签名 | 4 参数 | 0 参数 | 0 参数 |
| 表单数据 | **独立 ActionForm** | Action 字段 + getter/setter | Action 字段 + `@StrutsParameter` |
| 配置文件 | `struts-config.xml` | `struts.xml` | `struts.xml` |
| URL 后缀 | `.do` | `.action`（默认） | `.action`（默认） |
| Servlet API | `javax.servlet 2.5` | `javax.servlet 3.1` | `jakarta.servlet 6.0` |
| JDK | JDK 5/6 | JDK 7 | **JDK 17+** |
| 注解 | 不支持 | 支持（`@Action` 等） | 支持（`@StrutsParameter` 必需） |
| 国际化 | `<message-resources>` | `struts.properties` + `global.properties` | 同 2.x |
| 拦截器 | 无（一律继承 RequestProcessor） | 一等公民 | 一等公民 |
| OGNL | 无（用 BeanUtils） | 一等公民 | 一等公民（默认严格） |
| 状态 | **2013 EOL** | 2018 EOL | 2026 主流 |

### 7.2 配置文件名差异

- ❌ `struts-config.xml`（Struts 1）
- ✅ `struts.xml`（Struts 2+）

**这是新人最容易踩的坑**——搜教程时如果搜 `struts.xml`，看到 Struts 1 时代的 `struts-config.xml`，会以为是同一文件。

### 7.3 ActionForm 模式 → Action 属性模式

Struts 1 的设计哲学："表单数据"和"业务逻辑"是**两个东西**，必须分两个类（ActionForm + Action）。

Struts 2 的设计哲学："表单数据"就是"Action 的 setter"，**不需要单独的 Bean**——少一个类、少一次类型转换、少一个配置文件声明。

现代视角：Struts 2 的设计更优——但代价是 Action 同时承担"数据载体"和"业务逻辑"两个职责，违反了 SRP（单一职责原则）。Spring MVC 在这一点上走得更远——**Controller 完全无状态**，表单数据用单独的 `@ModelAttribute` POJO 接收。

### 7.4 强类型 vs 弱类型

| 维度 | Struts 1 | Struts 2 | Spring MVC |
|------|----------|----------|------------|
| Form 类型 | 强类型（必须 cast 到具体 Form 类） | 弱类型（OGNL 反射） | 强类型（`@ModelAttribute` POJO） |
| 类型转换 | 显式（`ActionForm` 子类覆写） | 框架自动 + 可配置 Converter | 框架自动 + 可自定义 Converter |

## 8. 测试验证

### 8.1 单元测试

```bash
mvn -pl struts1-demo-01-helloworld test
```

预期：1 个测试通过（`testFormBean`），因为只测了 HelloForm 的 setter（不依赖 Struts runtime）。

**为什么没有 StrutsTestCase？**

Struts 1 的测试基础设施（`org.apache.struts.mock` + `MockStrutsTestCase`）依赖 Struts 1 自身的 classloader 初始化，在 Jetty 9 + Servlet 2.5 环境下兼容性有问题。所以本 demo 退而求其次，只测 ActionForm 的纯 setter 逻辑。

### 8.2 启动后 curl 验证

```bash
mvn -pl struts1-demo-01-helloworld jetty:run &
sleep 10

# 1. 表单页（直接访问 hello.jsp，不经过 Struts）
curl -i http://localhost:8080/struts1-demo-01-helloworld/hello.jsp
# 预期：HTTP 200 + HTML 含 <form action="hello.do">

# 2. 提交表单（模拟 POST）
curl -i -X POST -d "name=World" http://localhost:8080/struts1-demo-01-helloworld/hello.do
# 预期：HTTP 200 + HTML 含 "Hello, World! (from Struts 1.3.10)"
```

## 9. 常见问题

### 9.1 启动报 `java.lang.ClassNotFoundException: javax.servlet...`

JBoss 仓库没配。检查父 POM 是否有 `<repositories>` 加 jboss-public-repository，且能访问 `https://repository.jboss.org/nexus/`。

如果不能访问外网，需要提前 `mvn dependency:get` 把 jar 下载到本地仓库。

### 9.2 启动报 `ActionServlet cannot be cast to javax.servlet.Servlet`

Servlet API 版本不对。Struts 1 的 ActionServlet 用 javax.servlet 2.5 接口；如果引入的是 jakarta.servlet（2.5 后的版本），就会报这个错。本 demo 已固定 javax.servlet 2.5。

### 9.3 访问 `/hello.do` 返回 404

ActionServlet 没注册或 URL 模式不匹配。检查 `web.xml` 的 `<url-pattern>` 是否是 `*.do`。

### 9.4 表单提交后 JSP 显示空 greeting

`HelloAction` 没把 `greeting` 放到 request。检查 `request.setAttribute("greeting", ...)` 是否执行。

### 9.5 JSP 找不到 `<html:form>` 标签

`<%@ taglib uri="http://struts.apache.org/tags-html" prefix="html" %>` 没声明，或 `struts-taglib` 依赖没下载到。

### 9.6 编译报 `package javax.servlet does not exist`

JBoss 规范包没下载到。`mvn -pl struts1-demo-parent install` 父项目先，确保 jboss 仓库生效。

## 10. 历史背景

### 10.1 Struts 1 的时代背景

- **2000-05**：Struts 1.0 发布（Apache Jakarta 项目）
- **2001-2005**：Java Web 框架事实标准（与 JSP/Servlet/EJB 并称"J2EE 四件套"）
- **2005**：Spring MVC 1.0 发布，开始蚕食市场份额
- **2007**：Struts 2（与 WebWork 合并）发布
- **2013-05**：Struts 1.3.10 发布（**最后一个版本**，同日宣布 EOL）
- **2013+**：所有新项目建议用 Struts 2 / Spring MVC，老项目维护为主

### 10.2 为什么 Struts 1 失败？

1. **侵入式设计**：Action 必须 extends Action（强耦合框架）
2. **类型转换繁琐**：ActionForm 写错就 500
3. **配置繁琐**：所有 Action + Form + Forward 都在 struts-config.xml 一个文件
4. **单 Servlet 瓶颈**：所有请求都过 ActionServlet
5. **测试困难**：Action 强依赖 servlet API
6. **零拦截器概念**：横切关注点（AOP、权限）只能通过继承 RequestProcessor hack

### 10.3 Struts 1 留下的遗产

虽然 Struts 1 死了，但它的**设计思想**影响了后来所有框架：

- **MVC 1.0**：Action / Form / View 三分离
- **Forward 概念**：Action 返回 forward 名而不是路径（关注点分离）
- **国际化基础设施**：`<message-resources>` 模式被 Spring 借鉴
- **标签库**：`<html:form>` 这种"表单自动绑定"思想成了行业标准

## 11. 对应学习文档

主线文档中提及 Struts 1 的位置：

- [`struts2-learn/00-Struts历史与1→2→7演进.md`](../../../struts2-learn/00-Struts历史与1→2→7演进.md) — Struts 1→2 演进详情
- [`struts2-learn/15-高级Action特性.md`](../../../struts2-learn/15-高级Action特性.md) § 1 "Action 形态演进"
- [`struts2-learn/19-Struts-vs-SpringMVC对比.md`](../../../struts2-learn/19-Struts-vs-SpringMVC对比.md) — Struts 1 vs 2 vs Spring MVC
- [`struts2-learn/20-面试高频问题汇总.md`](../../../struts2-learn/20-面试高频问题汇总.md) — 面试题"Struts 1 和 Struts 2 的核心区别？"
- [`struts2-learn/04-Action详解.md`](../../../struts2-learn/04-Action详解.md) — Struts 2 Action 详解（与 Struts 1 对比）

## 12. 快速跳转

- 下一个 demo：[`struts1-demo-02-actionform`](../struts1-demo-02-actionform/README.md)（ActionForm 校验）
- 父项目 README：[`struts1-demo-parent/README.md`](../README.md)
- Struts 2 主线：[`struts2-demo-parent/demo-01-helloworld`](../struts2-demo-parent/demo-01-helloworld/README.md)
- Struts 2 → 1 桥接演示：[`struts2-ancient-demo-parent/ancient-demo-04-struts1-plugin`](../struts2-ancient-demo-parent/ancient-demo-04-struts1-plugin/README.md)
