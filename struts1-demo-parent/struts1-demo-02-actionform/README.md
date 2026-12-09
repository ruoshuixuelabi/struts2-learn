# struts1-demo-02: Struts 1 ActionForm 校验

> **Struts 1.3.10**演示 `ActionForm.validate()` 模式：表单数据通过独立的 `ActionForm` 子类承载，校验逻辑在 `validate(mapping, request)` 方法里手动实现，返回 `ActionErrors` 对象。本 demo 用一个"用户注册"表单（用户名 + 邮箱 + 年龄）跑通整套校验流程。

---

## 1. 一句话定位

**Struts 1 的表单校验**完全靠 `ActionForm.validate()` 方法——开发者**手动写 if/else**，把错误塞进 `ActionErrors` 对象。框架根据 `<action validate="true">` 自动调用 `validate()`，如果有错误就 forward 回 `<action input="/register.jsp">` 指定的页面。这是 2000 年代典型的"自己造轮子"校验模式——比 Struts 2 的 Bean Validation（JSR-303）早了 10 年。

**⚠️ Struts 1 已 EOL**——本 demo 用于**对照**：
- Struts 1 手写 `validate()` vs Struts 2 `@Valid` + JSR-303 注解
- Struts 1 `ActionErrors` vs Struts 2 `FieldError`
- Struts 1 `<html:messages>` vs Struts 2 `<s:fielderror>`

## 2. 学习目标

读完本 demo，你应该能：

- 掌握 Struts 1 的 **ActionForm 校验三件套**：`validate()` 方法 + `ActionErrors` + `<html:messages>` 标签
- 理解 `<action validate="true">` 何时触发校验、何时跳过
- 看懂 `ApplicationResources.properties` 资源文件在错误消息中的角色
- 对比 Struts 1 手写校验 vs Struts 2 注解校验的代码量与可维护性
- 复现"国际化错误消息"的最早实现模式

## 3. 前置依赖

| 项 | 版本/规格 |
|---|---|
| Struts | **1.3.10** |
| JDK | **1.8** |
| Servlet API | **javax.servlet 2.5**（JBoss 规范包） |
| 容器 | **Jetty 9.2.30.v20200428** |
| 测试 | JUnit 4.12（仅 Pojo 测试） |

依赖同 [`struts1-demo-01-helloworld`](../struts1-demo-01-helloworld/README.md)，额外无。

## 4. 项目结构

```
struts1-demo-02-actionform/
├── pom.xml
├── src/main/java/com/example/learn/struts1/demo02/
│   ├── RegisterAction.java                       # 业务 Action
│   └── RegisterForm.java                         # 表单 Bean（含 validate() 方法）
├── src/main/resources/
│   ├── ApplicationResources.properties          # 错误消息资源（默认 locale）
│   └── ApplicationResources_zh_CN.properties    # 中文错误消息（locale=zh_CN 时生效）
├── src/main/webapp/
│   ├── register.jsp                              # 注册表单 + 错误消息展示
│   ├── success.jsp                               # 注册成功页
│   └── WEB-INF/
│       ├── struts-config.xml                     # 配置 Action + Form + 资源文件
│       └── web.xml                               # 注册 ActionServlet
└── src/test/java/.../demo02/
    └── RegisterActionTest.java                   # Pojo 测试（仅 Form setter）
```

### 4.1 文件作用逐项

| 文件 | 作用 |
|------|------|
| `RegisterAction.java` | 处理成功逻辑：从 Form 读 username → 塞 request → forward 到 success.jsp |
| `RegisterForm.java` | **核心**：含 `validate()` 方法的表单 Bean |
| `ApplicationResources.properties` | 错误消息键值对（默认英文） |
| `ApplicationResources_zh_CN.properties` | 中文错误消息（按 locale 切换） |
| `register.jsp` | 表单 + 用 `<html:messages>` 渲染错误消息 |
| `success.jsp` | 成功页 |
| `struts-config.xml` | **关键差异**：`validate="true"`（开启校验）+ `input="/register.jsp"`（校验失败时回退） |

## 5. 编译与运行

### 5.1 编译

```bash
mvn -pl struts1-demo-02-actionform -am install -DskipTests
```

### 5.2 运行

```bash
cd struts2/demos/struts1-demo-parent/struts1-demo-02-actionform
mvn jetty:run
```

### 5.3 访问 URL

| URL | 触发路径 |
|-----|----------|
| http://localhost:8080/struts1-demo-02-actionform/register.do | 注册表单页（GET） |
| POST http://localhost:8080/struts1-demo-02-actionform/register.do | 提交表单（POST，触发校验） |

### 5.4 测试场景

| 输入 | 期望结果 |
|------|----------|
| 全部为空 | 返回 register.jsp，3 条错误消息 |
| username="abc" | 通过 username 校验，但 email/age 失败 |
| email="bad" | email 校验失败（不含 `@`） |
| age="200" | age 校验失败（> 150） |
| 全部合法 | forward 到 success.jsp，显示注册信息 |

## 6. 核心机制讲解

### 6.1 Struts 1 校验链路

```
浏览器 POST /register.do
    ↓ ActionServlet 接收
    ↓ 查 struts-config.xml 找到 <action validate="true">
    ↓ 实例化 RegisterForm + 把请求参数填进去
调用 RegisterForm.validate(mapping, request)
    ↓ 校验逻辑 if/else
返回 ActionErrors（如果有错）
    ↓
if (errors.isEmpty()) {
    调用 RegisterAction.execute(mapping, form, request, response);
    forward 到 success.jsp
} else {
    saveErrors(request, errors);  // 把 errors 塞 request
    forward 到 <action input="/register.jsp"> 指定的页面
}
register.jsp 用 <html:messages> 渲染错误
```

### 6.2 关键代码逐文件解析

#### 6.2.1 `RegisterForm.java` 的 `validate()` 方法（核心）

```java
public class RegisterForm extends ActionForm {
    private String username;
    private String email;
    private int age;

    @Override
    public ActionErrors validate(ActionMapping mapping, HttpServletRequest request) {
        ActionErrors errors = new ActionErrors();
        if (username == null || username.length() < 3) {
            errors.add("username", new ActionMessage("error.username.required"));
        }
        if (email == null || !email.contains("@")) {
            errors.add("email", new ActionMessage("error.email.invalid"));
        }
        if (age < 0 || age > 150) {
            errors.add("age", new ActionMessage("error.age.range"));
        }
        return errors;
    }

    @Override
    public void reset(ActionMapping mapping, HttpServletRequest request) {
        this.age = 0;
    }

    // getter / setter 略
}
```

**3 个关键点**：

1. **`validate()` 必须覆写**——这是 Struts 1 的校验入口
2. **`errors.add("fieldName", new ActionMessage("error.key"))`**——key 在资源文件里查
3. **`reset()` 也很重要**——每次请求前清空字段（特别是 int 这种基本类型）

**注意 `ActionMessage("error.username.required")`**：

- `error.username.required` 是**资源 key**，**不是**字符串本身
- 实际消息在 `ApplicationResources.properties` 里：`error.username.required=用户名不能为空`

#### 6.2.2 `RegisterAction.java` 的"无校验逻辑"

```java
public class RegisterAction extends Action {
    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm form,
                                 HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        RegisterForm registerForm = (RegisterForm) form;
        request.setAttribute("username", registerForm.getUsername());
        return mapping.findForward("success");
    }
}
```

**注意**：Action 自己**不做校验**——校验完全在 Form 里。

这是 Struts 1 的设计哲学："Form 负责校验 + 数据，Action 负责业务"。Action 假设 Form 校验通过。

#### 6.2.3 `struts-config.xml` 的校验配置

```xml
<action path="/register"
        type="...RegisterAction"
        name="registerForm"
        scope="request"
        validate="true"                  <!-- 关键：开启校验 -->
        input="/register.jsp">           <!-- 关键：校验失败回退页 -->
    <forward name="success" path="/success.jsp"/>
</action>
```

**两个关键属性**：

1. **`validate="true"`**：Struts 1 自动调用 `RegisterForm.validate()`。如果 `validate="false"`（或不写），校验被完全跳过。
2. **`input="/register.jsp"`**：校验失败时，框架 forward 到这个页面（不是 success.jsp）。

**对比 Struts 2**：Struts 2 用 `xml` 配置或 `@Valid` 注解；错误回退靠 `<result name="input">`，不是 `input` 属性。

#### 6.2.4 `ApplicationResources.properties` 的消息资源

```properties
# 默认（英文或 unicode 转义的中文）
error.username.required=用户名不能为空
error.email.invalid=邮箱格式不正确
error.age.range=年龄必须在 1 到 150 之间
```

> ⚠️ **注意文件编码**——`.properties` 默认是 ISO-8859-1，中文必须用 `\u` 转义（**不能**直接写 UTF-8 中文）。本 demo 的两个 properties 文件内容是相同的 unicode 转义中文。

实际解码后内容：

```properties
error.username.required=用户名不能为空
error.email.invalid=邮箱格式不正确
error.age.range=年龄必须在 1 到 150 之间
```

#### 6.2.5 `struts-config.xml` 的资源文件声明

```xml
<message-resources parameter="ApplicationResources" null="false"/>
```

告诉 Struts 1：**i18n 消息从 `ApplicationResources.properties` 读取**。`null="false"` 表示找不到 key 时**报错**（不静默吞掉）。

#### 6.2.6 `register.jsp` 的错误消息渲染

```jsp
<%@ taglib uri="http://struts.apache.org/tags-html" prefix="html" %>
<html:messages id="err">
    <div style="color:red">• ${err}</div>
</html:messages>
<html:form action="/register">
    Username: <html:text property="username"/><br/>
    Email: <html:text property="email"/><br/>
    Age: <html:text property="age"/><br/>
    <html:submit value="Register"/>
</html:form>
```

**`<html:messages>` 的作用**：遍历 request 里的 ActionErrors，逐条渲染。`${err}` 是每条错误消息（已经被资源文件 lookup 过）。

**对比 Struts 2**：

```jsp
<%@ taglib prefix="s" uri="/struts-tags" %>
<s:fielderror fieldName="username"/>
<s:form action="/register">
    <s:textfield name="username"/>
</s:form>
```

Struts 2 的 `<s:fielderror>` 按字段渲染错误（更精细），而不是把全部错误堆一起。

### 6.3 国际化（i18n）机制

`ApplicationResources_zh_CN.properties` 的存在让 Struts 1 能根据请求 locale 切换消息：

```
浏览器请求 Header: Accept-Language: zh-CN
    ↓ Struts 1 内部
读 ApplicationResources_zh_CN.properties
    ↓ 显示中文错误消息

浏览器请求 Header: Accept-Language: en-US
    ↓
读 ApplicationResources.properties
    ↓ 显示英文（这里是 unicode 中文，但按规则应放英文）
```

**本 demo 的两个 properties 文件内容一样**——是为了演示机制，不是为了真的翻译。生产项目必须真的翻译。

## 7. 与主线 Struts 7.5.1 的关键差异

### 7.1 校验模式代际对比

| 维度 | Struts 1.3.10 | Struts 2.3.37 | Struts 7.5.1 |
|------|---------------|---------------|--------------|
| 校验方式 | **手写 `validate()`** | XML 校验 + 注解 + Bean Validation | XML 校验 + `@Valid` + Bean Validation |
| 校验位置 | **ActionForm 子类** | Action 方法 或 XML | Action 方法（用 `@Valid`） |
| 错误对象 | `ActionErrors`（key-value） | `FieldError`（按 field 聚合） | 同 Struts 2 |
| 错误消息 | `ApplicationResources.properties`（ISO-8859-1） | `global.properties`（UTF-8） | 同 Struts 2 |
| 注解支持 | ❌ | ✅（`@RequiredStringValidator` 等） | ✅（JSR-303：`@NotNull` 等） |
| 国际化 | `<message-resources>` | `struts.properties` | `struts.properties` |
| 类型转换 | 手动 | 自动 + `Conversion` 拦截器 | 自动 + `@TypeConversion` |

### 7.2 ActionForm 校验 vs Bean Validation 对照

**Struts 1（ActionForm 手写校验）**：

```java
public ActionErrors validate(...) {
    ActionErrors errors = new ActionErrors();
    if (username == null || username.length() < 3) {
        errors.add("username", new ActionMessage("error.username.required"));
    }
    return errors;
}
```

**Struts 7.5.1（Bean Validation 注解）**：

```java
public class RegisterAction extends ActionSupport {
    @NotNull(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度必须在 3-20 之间")
    private String username;

    // execute() 不需要任何校验代码
}
```

**对比**：

| 维度 | Struts 1 | Struts 7 |
|------|----------|----------|
| 代码量 | 5 行校验代码 + 1 个资源文件 | 2 个注解 + 1 个 properties |
| 关注点分离 | 校验在 Form，业务在 Action | 校验注解直接放 Action 字段上 |
| 可复用 | Form 类被多个 Action 共享 | 注解可放任何 POJO |
| 测试 | 必须 mock ActionForm | 直接测 POJO 字段 |
| 行业趋势 | ❌ 已被淘汰 | ✅ JSR-303 是 Java 标准 |

### 7.3 其他差异

`xwork2` → `struts2`、`.ng.` 段移除、DTD 2.3 → 6.0、`javax` → `jakarta`、Jetty 9 → 12 等——与 [`ancient-demo-01-codebehind/README.md` §7](../ancient-demo-02-jsf/README.md) 一致。

**注意**：Struts 1 与主线 Struts 2 的差异更"根本性"（Servlet vs Filter、extends Action vs POJO），Struts 2.3 → 7.3 差异是"演进性"。

## 8. 测试验证

### 8.1 单元测试

```bash
mvn -pl struts1-demo-02-actionform test
```

预期：1 个测试通过（`testValidation`），但只测了 `form.getUsername() == null`——**没有真的跑校验逻辑**。

**为什么？**

Struts 1 的 `validate()` 需要 `ActionMapping` + `HttpServletRequest` 参数，单测里 mock 这两个太麻烦。本 demo 退而求其次。

### 8.2 启动后 curl 验证

```bash
mvn -pl struts1-demo-02-actionform jetty:run &
sleep 10

# 1. 空表单提交
curl -i -X POST http://localhost:8080/struts1-demo-02-actionform/register.do
# 预期：HTTP 200 + HTML 含 3 条错误消息

# 2. 合法表单
curl -i -X POST -d "username=alice&email=alice@example.com&age=25" \
    http://localhost:8080/struts1-demo-02-actionform/register.do
# 预期：HTTP 200 + HTML 含 "alice" + "alice@example.com" + "25"

# 3. 校验失败
curl -i -X POST -d "username=ab&email=bad&age=200" \
    http://localhost:8080/struts1-demo-02-actionform/register.do
# 预期：HTTP 200 + HTML 含 3 条错误消息
```

## 9. 常见问题

### 9.1 启动报 `MissingResourceException: Can't find bundle for base name ApplicationResources`

资源文件没在 classpath。检查 `src/main/resources/ApplicationResources.properties` 是否被正确打包到 `WEB-INF/classes/`。

### 9.2 错误消息显示为 `???error.username.required???`

资源 key 找不到。检查 properties 文件名是否匹配 `<message-resources parameter="ApplicationResources"/>` 中的 `ApplicationResources`（**不带 `.properties` 后缀**）。

### 9.3 中文消息乱码

properties 文件不是 ISO-8859-1 编码或没用 `\u` 转义。Maven 编译 properties 时不会自动转码——必须**手动**用 native2ascii 或 IDE 转。

**本 demo 已处理**：两个 properties 文件都是 unicode 转义。

### 9.4 校验没生效（错误表单也能成功）

`struts-config.xml` 的 `<action validate="false">`——必须改成 `"true"`。

### 9.5 校验失败但页面没有错误消息

`<html:messages>` 标签没声明或 namespace 错。检查 `<%@ taglib uri="http://struts.apache.org/tags-html" prefix="html" %>`。

### 9.6 `validate()` 抛异常

通常是 `ActionMessage` 构造时找不到 key（资源文件没编译进去）。检查 `target/classes/ApplicationResources.properties` 是否存在。

## 10. 历史背景

### 10.1 Struts 1 校验模式为什么被淘汰？

**核心问题**：

1. **代码冗长**：每个 Form 类都要写 5-20 行 `validate()`
2. **关注点错位**：校验在 Form（数据层），但实际校验的是 Action 业务
3. **难复用**：校验逻辑跟 Form 类绑定，无法跨 Form 共享
4. **错误消息管理**：必须用 ISO-8859-1 + `\u` 转义（2000 年代的限制）
5. **无注解**：所有都靠 XML 字符串

**JSR-303 Bean Validation（2009 年发布）**解决了所有这些问题——这就是为什么 Spring Boot / Jakarta EE 全面拥抱注解式校验。

### 10.2 现代等价实现（Struts 7.5.1 + Bean Validation）

如果今天写同样的注册表单：

```java
public class RegisterAction extends ActionSupport {
    @NotNull(message = "{username.required}")
    @Size(min = 3, max = 20, message = "{username.size}")
    private String username;

    @NotNull(message = "{email.required}")
    @Email(message = "{email.invalid}")
    private String email;

    @Min(value = 0, message = "{age.min}")
    @Max(value = 150, message = "{age.max}")
    private Integer age;

    public String execute() {
        message = "已保存：" + username + "（" + email + "，age=" + age + "）";
        return SUCCESS;
    }
    // getter / setter 略
}
```

**对比**：

| 维度 | Struts 1 (本 demo) | Struts 7 (现代) |
|------|---------------------|-----------------|
| 校验代码行数 | 12 行 | 6 行注解 |
| 资源文件 | 必须（ISO-8859-1） | 可选（UTF-8） |
| 可测试性 | 难（依赖 ActionMapping） | 简单（普通 POJO） |
| 类型安全 | ❌ 字符串 key | ✅ 注解 + 编译期检查 |
| IDE 支持 | ❌ key 无补全 | ✅ 注解有补全 |
| 国际化 | ✅ | ✅ |
| 跨框架复用 | ❌ 绑定 Struts 1 | ✅ 标准 JSR-303 |

主线对应 demo：[`struts2-demo-parent/demo-18-validation-annotation`](../struts2-demo-parent/demo-18-validation-annotation/README.md)（Bean Validation + JSR-303 完整演示）。

## 11. 对应学习文档

- [`struts2-learn/00-Struts历史与1→2→7演进.md`](../../../struts2-learn/00-Struts历史与1→2→7演进.md)
- [`struts2-learn/15-高级Action特性.md`](../../../struts2-learn/15-高级Action特性.md) § 1 "Action 形态演进"
- [`struts2-learn/16-验证框架（XML+注解）.md`](../../../struts2-learn/16-验证框架（XML+注解）.md) — Struts 2 校验全解
- [`struts2-learn/19-Struts-vs-SpringMVC对比.md`](../../../struts2-learn/19-Struts-vs-SpringMVC对比.md) — 校验模式对比
- [`struts2-learn/20-面试高频问题汇总.md`](../../../struts2-learn/20-面试高频问题汇总.md) — 面试题"Struts 1 vs Struts 2 校验模式"
- [`struts2-learn/29-插件-Bean-Validation.md`](../../../struts2-learn/29-插件-Bean-Validation.md) — Bean Validation 插件详解

## 12. 快速跳转

- 上一个 demo：[`struts1-demo-01-helloworld`](../struts1-demo-01-helloworld/README.md)
- 父项目 README：[`struts1-demo-parent/README.md`](../README.md)
- 主线 Bean Validation 对照：[`struts2-demo-parent/demo-18-validation-annotation`](../struts2-demo-parent/demo-18-validation-annotation/README.md)
