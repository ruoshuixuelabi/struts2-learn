# Demo 38: 资源隔离拦截器（coep / coop / fetchMetadata）

演示 Struts 7.x `defaultStack` 里的三个资源隔离拦截器：
`coep`（Cross-Origin-Embedder-Policy）、`coop`（Cross-Origin-Opener-Policy）、
`fetchMetadata`（Fetch Metadata 请求来源校验）。

## ⚠️ 先纠正一个常见误解

这三个拦截器**从 Struts 7.0.0 起就已经在核心 `defaultStack` 里**了
（实测：把 7.0.0 的 `struts2-core` jar 解包，`struts-default.xml` 的 `defaultStack` 里
就有 `coep`/`coop`/`fetchMetadata`）。

官方 7.4.0 版本说明的 WW-5718 说的是把它们加进 **REST 与 BeanValidation 插件的栈**，
**不是**核心栈。⇒ 教程不能说「7.5.0 才把资源隔离加进核心栈」。

7.3.0 → 7.5.1 之间核心 `defaultStack` 唯一的变化是**新增 `actionExtension`**
（实测拦截器数 24 → 25）。

## 三个拦截器做什么

| 拦截器 | 行为 | 实测依据 |
|---|---|---|
| `coep` | 响应加 `Cross-Origin-Embedder-Policy: require-corp`（`enforcingMode=true` 时改用 `Cross-Origin-Embedder-Policy-Report-Only`） | `CoepInterceptor.beforeResult()` |
| `coop` | 响应加 `Cross-Origin-Opener-Policy: <mode>`（默认 `same-origin`） | `CoopInterceptor.beforeResult()` |
| `fetchMetadata` | 按浏览器发的 `Sec-Fetch-Site` / `Sec-Fetch-Mode` / `Sec-Fetch-Dest` 判定，跨站且非「简单顶层导航」⇒ 返回 **403** | `StrutsResourceIsolationPolicy.isRequestAllowed()` |

`fetchMetadata` 的判定规则（实测自源码）：

1. 没有 `Sec-Fetch-Site` 头 ⇒ **放行**（老浏览器不发这个头）
2. `Sec-Fetch-Site` 是 `same-origin` / `same-site` / `none` ⇒ **放行**
3. 否则只看是不是「简单顶层导航」：
   `Sec-Fetch-Mode: navigate` **且** 方法是 `GET`/`HEAD` **且** `Sec-Fetch-Dest` 不是
   `embed`/`object` ⇒ 放行；**其余一律拒绝（403）**

## 启动

```bash
mvn -pl demo-38-resource-isolation jetty:run
```

访问：http://localhost:8080/demo-38-resource-isolation/isolation.action

用浏览器的开发者工具看 Response Headers，能看到 `Cross-Origin-Embedder-Policy` 与
`Cross-Origin-Opener-Policy` 两个头。

## 测试

```bash
mvn -pl demo-38-resource-isolation test
```

8 个用例（`IsolationActionTest`）覆盖：

- 无 `Sec-Fetch-Site` 头 ⇒ 放行
- `same-origin` / `same-site` / `none` ⇒ 放行
- 跨站 + `navigate` + `document` + **GET** ⇒ 放行（简单顶层导航）
- 跨站 + `navigate` + `document` + **POST** ⇒ **403**（与方法对照，仅方法不同）
- 跨站 + `navigate` + `embed` ⇒ 403
- 跨站 + `cors` 模式 ⇒ 403

> 第 4 条与第 5 条构成**对照组**：请求头完全相同，只有方法不同，
> 结果从放行变成 403 —— 证明拒绝确实是由**请求方法**触发的。

## 踩坑备忘

1. **403 之后还需要配一个 result**：`fetchMetadata` 拒绝时返回的结果码是字符串 `"403"`，
   Struts 找不到同名 result 会抛
   `No result defined for action ... and result 403`。
   ⇒ 本 demo 用 `<global-results>` 配了 `403` → `/forbidden.jsp`。
2. **`exemptedPaths` 匹配的是「应用请求路径」**（含 `.action` 扩展名），
   不是 contextPath（WW-5846）。例：`/public-endpoint.action`。
3. 三个拦截器都继承 `AbstractInterceptor`，共享 `setDisabled(String)`
   ⇒ `<param name="disabled">true</param>` 可整体关闭。

## 对应文档

参见 `struts2-learn/53-资源隔离拦截器.md`
