# ancient-demo-04: Struts 1 桥接插件

> **远古版本（Struts 2.3.37）**演示 `struts2-struts1-plugin`：让 Struts 2 应用**复用已有的 Struts 1 Action 和 ActionForm**，无需重写历史代码。这是企业级 Struts 1→Struts 2 渐进迁移的关键工具。

---

## 1. 一句话定位

**Struts 1 桥接插件**（`struts2-struts1-plugin`）让 Struts 2 框架**直接调用 Struts 1 时代的 `org.apache.struts.action.Action` 子类**，并复用 Struts 1 的 `ActionForm` 做表单绑定。本 demo 同时引入了 `struts-core:1.3.10`（Struts 1 核心）和 Struts 2 核心，演示两套框架在同一 webapp 里共存。

**⚠️ 该插件在 Struts 2.5 已被移除**——现代项目如果需要 Struts 1 代码，要么彻底迁移，要么用 REST API 桥接，不再依赖框架级插件。

## 2. 学习目标

读完本 demo，你应该能：

- 理解 Struts 2.3 时代"渐进迁移"理念——从 Struts 1 平滑过渡到 Struts 2
- 掌握 `org.apache.struts2.s1.Struts1Action` 这个**适配器类**的桥接原理
- 看懂 `<param name="className">` 如何指向真正的 Struts 1 Action 类
- 理解 `struts1Stack` 拦截器栈如何模拟 Struts 1 的请求处理流程
- 复现"同一 webapp 既有 Struts 1 Action 又有 Struts 2 Action"的混合部署

## 3. 前置依赖

| 项 | 版本/规格 |
|---|---|
| Struts 2 | **2.3.37** |
| Struts 1 | **1.3.10**（同时引入，因为 plugin 需要 Struts 1 类） |
| JDK | **1.8** |
| Servlet API | **javax.servlet 3.1.0** |
| 容器 | **Jetty 9.2.30.v20200428** |
| 关键插件 | `struts2-struts1-plugin:2.3.37` |
| 测试 | JUnit 4.12（无测试代码） |

> **注意 pom 依赖**：必须**同时引入** `struts-core:1.3.10` 和 `struts2-struts1-plugin`。前者提供 Struts 1 类，后者提供桥接逻辑。本 demo 的 pom 显式声明了这两个。

## 4. 项目结构

```
ancient-demo-04-struts1-plugin/
├── pom.xml                                       # 双 Struts 依赖
├── src/main/java/com/example/learn/struts2/ancient04/
│   ├── Struts1LegacyAction.java                  # 真正的 Struts 1 Action
│   └── LegacyForm.java                           # 真正的 Struts 1 ActionForm
├── src/main/resources/
│   └── struts.xml                                # extends="struts1-default"，关键是 <param name="className">
├── src/main/webapp/
│   ├── struts1-result.jsp                        # 渲染 Action 字段
│   └── WEB-INF/web.xml
└── src/test/java/                                # 无测试
```

### 4.1 文件作用逐项

| 文件 | 作用 |
|------|------|
| `Struts1LegacyAction.java` | **真正的 Struts 1 Action**（`extends org.apache.struts.action.Action`）；这是从老项目搬过来的代码，**完全不用改** |
| `LegacyForm.java` | **真正的 Struts 1 ActionForm**；提供 `note` 字段 |
| `struts.xml` | `extends="struts1-default"`（不是 struts-default）；关键是用 `<param name="className">` 指向 Struts 1 类 |
| `struts1-result.jsp` | 通过 EL 表达式显示 `${message}`（来自 Struts 1 Action 设置的 request attribute） |

## 5. 编译与运行

### 5.1 编译

```bash
mvn -pl ancient-demo-04-struts1-plugin -am install -DskipTests
```

### 5.2 运行

```bash
mvn -pl ancient-demo-04-struts1-plugin jetty:run
```

### 5.3 访问 URL

| URL | 触发路径 |
|-----|----------|
| http://localhost:8080/ancient-demo-04-struts1-plugin/legacy.action | Struts 2 路由 → `Struts1Action` 适配器 → `Struts1LegacyAction.execute()` → `findForward("success")` → `/struts1-result.jsp` |

### 5.4 预期输出

```html
<h2>struts1-plugin 桥接结果</h2>
<p>Hello from Struts 1 Action called by Struts 2!</p>
<p style="color:gray">（上面这行来自一个 org.apache.struts.action.Action —— Struts 1 时代的类）</p>
```

## 6. 核心机制讲解

### 6.1 桥接的三层架构

```
浏览器 GET /legacy.action
    ↓
StrutsPrepareAndExecuteFilter（Struts 2 的 Filter）
    ↓ 查 struts.xml
找到 <action name="legacy" class="...Struts1Action">
    ↓ 框架创建 Struts1Action 适配器实例
Struts1Action.execute() 内部：
    1. 读 <param name="className"> → 实例化 Struts1LegacyAction
    2. 读 <param name="className">（在 scopedModelDriven 里）→ 实例化 LegacyForm
    3. 把 LegacyForm 塞进 request scope（模拟 Struts 1 的 form-bean scope）
    4. 调用 Struts1LegacyAction.execute(mapping, form, request, response)
    5. 拿到 ActionForward → 把 path 字符串返回给 Struts 2
Struts 2 拿到 forward path → 渲染 /struts1-result.jsp
```

### 6.2 关键代码逐文件解析

#### 6.2.1 `struts.xml` 的桥接配置（核心）

```xml
<package name="ancient04" namespace="/" extends="struts1-default">
    <action name="legacy" class="org.apache.struts2.s1.Struts1Action">
        <param name="className">com.example.learn.struts2.ancient04.Struts1LegacyAction</param>
        <interceptor-ref name="scopedModelDriven">
            <param name="className">com.example.learn.struts2.ancient04.LegacyForm</param>
            <param name="name">legacyForm</param>
            <param name="scope">request</param>
        </interceptor-ref>
        <interceptor-ref name="struts1Stack"/>
        <result name="success">/struts1-result.jsp</result>
    </action>
</package>
```

**5 个关键点**：

1. **`extends="struts1-default"`**：这是 struts1-plugin 提供的特殊 package，内含桥接用的拦截器栈和 result type。
2. **`class="org.apache.struts2.s1.Struts1Action"`**：这是**适配器**，不是真正的 Action。它本身是 Struts 2 Action，但内部转发给 Struts 1 Action。
3. **`<param name="className">`（第一个）**：指向真正的 Struts 1 Action 类。Struts1Action 适配器会通过反射实例化它。
4. **`<interceptor-ref name="scopedModelDriven">`**：拦截器在请求进入时实例化 LegacyForm，绑定到 request scope。
5. **`<interceptor-ref name="struts1Stack"/>`**：struts1-plugin 提供的拦截器栈，模拟 Struts 1 的表单填充 / 校验流程。

#### 6.2.2 `Struts1LegacyAction.java` 的"零修改"

```java
public class Struts1LegacyAction extends Action {
    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm form,
                                 HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        request.setAttribute("message", "Hello from Struts 1 Action called by Struts 2!");
        return mapping.findForward("success");
    }
}
```

**这段代码 100% 是 Struts 1 时代的写法**——直接拷贝到 Struts 2 项目就能运行（前提是配置了 struts1-plugin 桥接）。这就是插件的核心价值：**老代码完全不动，新代码用 Struts 2**。

注意 `mapping.findForward("success")`——这个 forward name 在 struts-config.xml（Struts 1 时代）里定义，但本 demo 把 forward 改成了 struts.xml 的 `<result name="success">/struts1-result.jsp</result>`。桥接器内部做了 name→path 的翻译。

#### 6.2.3 `LegacyForm.java` 的"零修改"

```java
public class LegacyForm extends ActionForm {
    private String note;
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
```

纯粹的 Struts 1 ActionForm——靠 `scopedModelDriven` 拦截器自动创建、绑定、注入到 request。

#### 6.2.4 `struts1-result.jsp` 的 EL 渲染

```jsp
<p>${message}</p>
```

`message` 是 Struts 1 Action 通过 `request.setAttribute("message", ...)` 设置的。JSP EL 直接读取——这里**没用** Struts 标签，因为数据是普通 request attribute，不是 OGNL ValueStack。

### 6.3 与 struts-config.xml 桥接的关系

本 demo 没有 struts-config.xml。**完整的企业迁移场景**通常这样：

```
struts2-demo-parent/
├── struts.xml              # 新 Action 用 Struts 2 配置
├── struts1-bridge.xml      # 老 Action 仍用 Struts 1 配置（如果需要复用老配置）
└── web.xml
    ├── StrutsPrepareAndExecuteFilter → struts.xml
    └── ActionServlet → struts1-bridge.xml（如果还保留 Struts 1 servlet）
```

但本 demo 简化了——**所有配置都在 struts.xml**，老 Action 通过 `className` 参数被复用。

## 7. 与主线 Struts 7.5.1 的关键差异

### 7.1 struts1-plugin 已移除

Struts 7.5.1 **不再支持** Struts 1 Action 复用。如果项目还依赖 Struts 1 类，必须：
1. **彻底重写**为 Struts 2 Action（推荐）
2. **用 REST 桥接**——把老 Action 暴露成 HTTP 接口，新 Action 通过 HTTP 调用
3. **用微服务拆分**——老模块独立部署，新模块通过 RPC 调用

### 7.2 `<param name="className">` 语法

Struts 2.3 时代的参数传递方式在主线仍可用，但**新代码更推荐**用 Spring 注入或 `@Action` 注解。

### 7.3 其他差异（与 ancient-demo-01 一致）

`xwork2` → `struts2`、`.ng.` 段移除、DTD 2.3 → 6.0、`javax` → `jakarta`、Jetty 9 → 12。详见 [`ancient-demo-01-codebehind/README.md` §7](../ancient-demo-01-codebehind/README.md)。

### 7.4 同时引入两套框架的风险

Struts 1 和 Struts 2 都有 `Action` 接口（同名但不同包），还有 `ActionForward`、`ActionMapping`、`ActionForm` 等同名类。本 demo 通过**包隔离**（Struts 1 用 `org.apache.struts.action.*`，Struts 2 用 `org.apache.struts2.*`）避免了大部分冲突，但仍存在：
- `commons-*` jar 版本冲突
- OGNL vs BeanUtils 反射行为差异
- 配置文件 schema 不兼容

主线不再支持这种"双框架共存"模式。

## 8. 测试验证

**无单元测试**。验证靠 `curl`：

```bash
mvn -pl ancient-demo-04-struts1-plugin jetty:run &
sleep 10

# 验证桥接生效
curl -s http://localhost:8080/ancient-demo-04-struts1-plugin/legacy.action | grep "Hello from Struts 1"
# 预期看到 "Hello from Struts 1 Action called by Struts 2!"
```

如果看到这行，说明 Struts 1 Action 真的被 Struts 2 调用了。

## 9. 常见问题

### 9.1 启动报 `ClassNotFoundException: org.apache.struts2.s1.Struts1Action`

`struts2-struts1-plugin` 没下载到。检查 pom 是否引入了这个插件（artifactId 是 `struts2-struts1-plugin`，**注意带数字 1**）。

### 9.2 启动报 `NoClassDefFoundError: org.apache.struts.action.Action`

`struts-core:1.3.10` 没引入。本 demo 的 pom 必须**同时引入**两个依赖。

### 9.3 访问 `legacy.action` 返回 404 而不是桥接

`struts.xml` 里 `<action>` 的 `class` 不是 `org.apache.struts2.s1.Struts1Action`，或者 `extends` 不是 `struts1-default`。

### 9.4 访问成功但 JSP 显示空 message

Struts 1 Action 里 `request.setAttribute("message", ...)` 没生效，或 JSP EL 写错（注意 `$` 不是 `#{`）。

## 10. 历史背景

### 10.1 为什么 struts1-plugin 被移除？

引用 Struts 2.5 发布说明：

> The struts1-plugin has been removed. Struts 1 has been EOL since 2013, and maintaining compatibility is no longer justified.

**深层原因**：
- Struts 1 **2013 年 EOL**，13 年后（2026）再维护桥接成本太高
- Struts 2 自身的拦截器栈已经能实现 struts1Stack 的功能
- 现代迁移工具（如 Struts 2 Migration Tools）能**自动转换**大部分 Struts 1 Action 到 Struts 2

### 10.2 现代迁移路径

如果今天接手一个 Struts 1 老项目，建议路径：

```
1. 评估代码量（几万行 vs 几十万行）
2. 如果 < 5 万行：直接用 IDE 重构 + 手写新 Action（1-2 周）
3. 如果 5-20 万行：先用 Struts 1 + Struts 2 共存（用本 demo 的插件模式）
4. 如果 > 20 万行：分模块渐进迁移，每模块用 REST 桥接
5. 终极方案：保留 Struts 1 系统，新功能用 Spring Boot / Spring MVC 重写
```

## 11. 对应学习文档

- [`struts2-learn/00-Struts历史与1→2→7演进.md`](../../../struts2-learn/00-Struts历史与1→2→7演进.md) — 详细讲 Struts 1→2 迁移史
- [`struts2-learn/15-高级Action特性.md`](../../../struts2-learn/15-高级Action特性.md) § 6 "Action 复用与桥接"
- [`struts2-learn/40-插件-已弃用与已移除史话.md`](../../../struts2-learn/40-插件-已弃用与已移除史话.md) — struts1-plugin 移除详情
- [`struts2-learn/43-依赖注入总览.md`](../../../struts2-learn/43-依赖注入总览.md) — 现代 Struts 2 复用代码的方式

主线无对应 demo（struts1-plugin 已移除）。Struts 1 自身的演示见 [`struts1-demo-parent/`](../struts1-demo-parent/README.md)。

## 12. 快速跳转

- 上一个 demo：[`ancient-demo-03-sitegraph`](../ancient-demo-03-sitegraph/README.md)
- 下一个 demo：[`ancient-demo-05-tiles3`](../ancient-demo-05-tiles3/README.md)
- 父项目 README：[`struts2-ancient-demo-parent/README.md`](../README.md)
- Struts 1 自身演示：[`struts1-demo-parent/`](../struts1-demo-parent/README.md)
