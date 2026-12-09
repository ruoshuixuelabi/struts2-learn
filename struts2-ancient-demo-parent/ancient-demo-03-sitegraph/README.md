# ancient-demo-03: SiteGraph 站点依赖图插件

> **远古版本（Struts 2.3.37）**演示 `struts2-sitegraph-plugin`：在运行时通过 `*.action/*.jsp` 的访问日志，自动绘制 Struts 应用内部的"Action ↔ JSP ↔ Result"依赖关系图。本 demo 不直接展示插件生成的图（需打开 URL `/sitegraph/sitegraph.action`），而是用 Action chain + Result chain 模拟"站点依赖"概念。

---

## 1. 一句话定位

**SiteGraph 插件**（`struts2-sitegraph-plugin`）是 Struts 2.3 时代的**开发期可视化工具**：把所有 Action、JSP、Result 类型的依赖关系生成可点击的网页图，方便新成员快速理解项目结构。本 demo 用三个互相 chain 的 Action 演示"Action 之间如何串联"，这是 SiteGraph 图里最有价值的边信息。

**⚠️ 该插件在 Struts 2.5 已被移除**——Struts 2.5 起改用 [`config-browser-plugin`](../../../struts2-learn/38-插件-Config-Browser.md) 提供类似但更轻量的可视化能力。

> ⚠️ **本 demo 的实际代码未触发 SiteGraph 的图生成**——因为图生成依赖插件拦截运行时请求，而 demo 没有先访问目标 Action 再看图。如果想看 SiteGraph 实际效果，需要在 `jetty:run` 启动后访问 `/sitegraph/sitegraph.action`。

## 2. 学习目标

读完本 demo，你应该能：

- 理解 Struts 2.3 时代"运行时依赖图"的设计理念
- 掌握 Struts 2 的 **Action chain**（`<result type="chain">`）用法
- 看懂 chain 模式下多个 Action 的执行顺序与 ValueStack 状态传递
- 区分 SiteGraph（2.5 前移除）vs config-browser-plugin（现代替代品）的功能差异
- 复现"一个请求触发多个 Action 执行"的链路模式

## 3. 前置依赖

| 项 | 版本/规格 |
|---|---|
| Struts 2 | **2.3.37** |
| JDK | **1.8** |
| Servlet API | **javax.servlet 3.1.0** |
| 容器 | **Jetty 9.2.30.v20200428** |
| 关键插件 | `struts2-sitegraph-plugin:2.3.37` |
| 测试 | JUnit 4.12（`ActionCTest` 已注释） |

## 4. 项目结构

```
ancient-demo-03-sitegraph/
├── pom.xml
├── src/main/java/com/example/learn/struts2/ancient03/
│   ├── ActionA.java                              # chain 的终点
│   ├── ActionB.java                              # chain 的中间
│   └── ActionC.java                              # chain 的起点
├── src/main/resources/
│   └── struts.xml                                # 配置 chain 链路
├── src/main/webapp/
│   ├── a.jsp                                     # 最终渲染的 JSP
│   └── WEB-INF/web.xml
└── src/test/java/.../ancient03/
    └── ActionCTest.java                          # 注释态
```

### 4.1 文件作用逐项

| 文件 | 作用 |
|------|------|
| `ActionA.java` | chain 终点，渲染 `/a.jsp`；提供 `msgA` 字段 |
| `ActionB.java` | chain 中间，自身 result 是 `<result type="chain">actionA</result>`；提供 `msgB` |
| `ActionC.java` | chain 起点，自身 result 是 `<result type="chain">actionB</result>`；提供 `msgC` |
| `struts.xml` | 三个 `<action>` 配置，演示 chain 链 |
| `a.jsp` | 同时显示 `msgA` / `msgB` / `msgC` 三个值（验证 ValueStack 在 chain 链路中的传递） |

## 5. 编译与运行

### 5.1 编译

```bash
mvn -pl ancient-demo-03-sitegraph -am install -DskipTests
```

### 5.2 运行

```bash
mvn -pl ancient-demo-03-sitegraph jetty:run
```

### 5.3 访问 URL

| URL | 触发链路 |
|-----|----------|
| http://localhost:8080/ancient-demo-03-sitegraph/actionC.action | ActionC → chain → ActionB → chain → ActionA → `/a.jsp` |
| http://localhost:8080/ancient-demo-03-sitegraph/actionB.action | ActionB → chain → ActionA → `/a.jsp` |
| http://localhost:8080/ancient-demo-03-sitegraph/actionA.action | ActionA → `/a.jsp`（直接） |
| http://localhost:8080/ancient-demo-03-sitegraph/sitegraph/sitegraph.action | **SiteGraph 插件生成的依赖图**（要先访问上面 3 个 Action 才有数据） |

### 5.4 预期输出（访问 actionC.action）

```html
<h2>chain 穿透成功</h2>
<p>A: 来自 ActionA</p>
<p>B: 来自 ActionB</p>
<p>C: 来自 ActionC（链的起点）</p>
```

如果三行都能看到，说明 ValueStack 在 chain 链路中**保留了所有 Action 的字段**——这是 SiteGraph 图里"边"的运行时证据。

## 6. 核心机制讲解

### 6.1 Action chain 的本质

`<result type="chain">actionB</result>` 不是 HTTP redirect，而是 **框架内部的"调用下一个 Action"**：

```
浏览器 GET /actionC.action
    ↓ StrutsPrepareAndExecuteFilter
ActionC.execute() → return "success"
    ↓ 查 struts.xml 找到 <result type="chain">actionB</result>
ActionChainResult.execute() → 创建 ActionB 实例 → 调用 ActionB.execute()
    ↓ 同样的链路
ActionB.execute() → "success" → chain → ActionA
    ↓
ActionA.execute() → "success" → <result>/a.jsp</result> → JSP 渲染
```

**关键点**：三个 Action **共享同一个 request**，ValueStack 是栈结构（**不是**丢弃前一个），所以 JSP 能读到三个 Action 的字段。

### 6.2 关键代码逐文件解析

#### 6.2.1 `struts.xml` 的链路定义

```xml
<action name="actionA" class="...ActionA">
    <result>/a.jsp</result>
</action>
<action name="actionB" class="...ActionB">
    <result type="chain">actionA</result>
</action>
<action name="actionC" class="...ActionC">
    <result type="chain">actionB</result>
</action>
```

**链路方向**：`actionC` → `actionB` → `actionA` → JSP。三个 Action 都返回 `success`，框架依次 chain。

**注意**：chain result 必须引用同 package 内的 action name（**不能跨 package**，除非加 namespace 前缀）。

#### 6.2.2 `ActionC.java` 的"链起点"角色

```java
public class ActionC extends ActionSupport {
    private String msgC = "来自 ActionC（链的起点）";
    public String getMsgC() { return msgC; }
    public String execute() { return SUCCESS; }
}
```

没有任何特殊代码——Action chain 是框架在 result 阶段做的，Action 自己**完全无感知**。这就是 SiteGraph 工具的价值：把框架层面的"调用关系"可视化出来。

#### 6.2.3 `a.jsp` 的 ValueStack 验证

```jsp
<%@ taglib prefix="s" uri="/struts-tags"%>
<p>A: <s:property value="msgA"/></p>
<p>B: <s:property value="msgB"/></p>
<p>C: <s:property value="msgC"/></p>
```

`msgA` / `msgB` / `msgC` 分别属于不同的 Action，但 ValueStack 在 chain 完成后**栈底→栈顶**依次是 ActionA → ActionB → ActionC（按执行顺序压栈，反向出栈）。`<s:property>` 从栈顶开始找，找不到往下，所以输出顺序是 A → B → C。

### 6.3 SiteGraph 插件本身做了什么

虽然本 demo 没有访问 `sitegraph.sitegraph.action` 看图，但插件的机制是：

1. 拦截所有 Action 调用
2. 记录 `<action> → <result> → <下一个 action 或 jsp>` 的关系
3. 生成 Graphviz / D3.js 可读的图数据
4. 暴露 `/sitegraph/sitegraph.action` 渲染 HTML

**实用价值**：新成员接手老项目时，能秒看"哪些 URL 会跳到哪些 JSP、有没有死链"。

## 7. 与主线 Struts 7.5.1 的关键差异

### 7.1 sitegraph-plugin 已移除 → config-browser-plugin 替代

Struts 7.5.1 主线用 `struts2-config-browser-plugin` 提供类似的"配置可视化"能力，但**不记录运行时调用关系**——只展示静态的 struts.xml 树。

主线对应 demo：[`struts2-demo-parent/demo-38-plugin-config-browser/`](../struts2-demo-parent/demo-38-plugin-config-browser/README.md)。

### 7.2 Action chain 的现代化

chain 在 Struts 7.x 仍然支持，但**新项目更推荐**：
- 用 Interceptor 复用横切逻辑（而不是 chain 串联 Action）
- 用 Redirect result 替代 chain（更清晰的 URL，避免 stateful 陷阱）

主线对照：[`struts2-learn/13-结果类型ResultType.md`](../../../struts2-learn/13-结果类型ResultType.md) § 4 "chain vs redirect-action"。

### 7.3 其他差异（与 ancient-demo-01 一致）

`xwork2` → `struts2`、`.ng.` 段移除、DTD 2.3 → 6.0、`javax` → `jakarta`、Jetty 9 → 12。详见 [`ancient-demo-01-codebehind/README.md` §7](../ancient-demo-01-codebehind/README.md)。

## 8. 测试验证

### 8.1 当前测试状态

`ActionCTest.java` 整段被注释，原因同 `ancient-demo-01`（StrutsTestCase 在 Jetty 9 下初始化失败）。

### 8.2 推荐的替代验证

```bash
mvn -pl ancient-demo-03-sitegraph jetty:run &
sleep 10

# 验证 chain 链路
curl -s http://localhost:8080/ancient-demo-03-sitegraph/actionC.action | grep "来自"
# 预期输出三行：A、B、C 的消息都在

# 验证 sitegraph 图（要先访问上面）
curl -s http://localhost:8080/ancient-demo-03-sitegraph/sitegraph/sitegraph.action | head -50
# 预期看到 HTML 含 "actionA", "actionB", "actionC" 的依赖图
```

## 9. 常见问题

### 9.1 访问 `actionC.action` 只看到 msgC 看不到 msgA/msgB

**原因**：chain 链路断了。最常见是 `struts.xml` 里 `actionB` 或 `actionA` 的 `<result type="chain">` 写错（比如引用了不存在的 action name）。

### 9.2 访问 `/sitegraph/sitegraph.action` 返回 404

SiteGraph 插件的 servlet 没注册。本 demo 的 `web.xml` 没显式注册，依赖插件的默认 servlet 配置。如果插件 jar 没下载完整，会 404。

### 9.3 ValueStack 顺序问题

`<s:property value="msgA"/>` 找 `msgA` 是从栈顶向下找。如果三个 Action 都有 `msgA` 字段，输出的是栈顶 Action 的——这是 OGNL 行为，新人容易踩坑。

## 10. 历史背景

### 10.1 为什么 SiteGraph 插件被移除？

> The sitegraph-plugin has been removed in 2.5. The Struts team decided that runtime dependency tracking was better suited for APM tools, not the framework.

**核心问题**：
- 运行时拦截有性能开销（生产环境不开）
- 生成的图只对开发期有用，但开发期通常用 IDE 跳转就够了
- 维护成本 vs 收益不成正比

### 10.2 现代替代方案

| 需求 | 远古方案 | 现代方案 |
|------|----------|----------|
| 看 Action 列表 | SiteGraph 节点 + struts.xml | config-browser-plugin |
| 看运行时调用链 | SiteGraph 边 | APM（SkyWalking / Pinpoint） |
| 看 JSP 与 Action 关联 | SiteGraph 边 | IDE 搜索 + grep |
| 看配置文件结构 | 手读 XML | IDE 插件（IntelliJ Struts 插件） |

## 11. 对应学习文档

- [`struts2-learn/00-Struts历史与1→2→7演进.md`](../../../struts2-learn/00-Struts历史与1→2→7演进.md)
- [`struts2-learn/13-结果类型ResultType.md`](../../../struts2-learn/13-结果类型ResultType.md) — `chain` result type 详解
- [`struts2-learn/38-插件-Config-Browser.md`](../../../struts2-learn/38-插件-Config-Browser.md) — SiteGraph 的现代替代品
- [`struts2-learn/40-插件-已弃用与已移除史话.md`](../../../struts2-learn/40-插件-已弃用与已移除史话.md)

主线对应 demo：[`struts2-demo-parent/demo-38-plugin-config-browser/`](../struts2-demo-parent/demo-38-plugin-config-browser/README.md)

## 12. 快速跳转

- 上一个 demo：[`ancient-demo-02-jsf`](../ancient-demo-02-jsf/README.md)
- 下一个 demo：[`ancient-demo-04-struts1-plugin`](../ancient-demo-04-struts1-plugin/README.md)
- 父项目 README：[`struts2-ancient-demo-parent/README.md`](../README.md)
