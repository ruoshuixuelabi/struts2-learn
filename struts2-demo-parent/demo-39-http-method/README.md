# Demo 39: HTTP 方法限制（@HttpGet 族 + struts.xml `http-method`）

演示 Struts 7.x 的 `httpMethod` 拦截器：用注解或 `struts.xml` 限定某个 action
允许的 HTTP 请求方法，不允许时按配置走「自定义 result」或「405 + Allow 头」。

## ⚠️ 先纠正两个常见误解

1. **这个能力不是 7.4/7.5 才有的** —— 实测 `struts2-core-7.5.1.jar` 里同样有
   `org/apache/struts2/interceptor/httpmethod/` 包（9 个类）。
   7.5.0 的新东西是**struts.xml 侧的 `http-method` 属性**（需要新的 `struts-7.5.dtd`）。
2. **XML 里是 `http-method` 属性（连字符、单数），不是 `httpMethods` 元素**。
   实测 `struts-6.5.dtd` 与 `struts-6.0.dtd` 的 `<action>` 上**都没有**这个属性，
   只有 **7.5.0 新增的 `struts-7.5.dtd`** 才有：
   ```
   http-method CDATA #IMPLIED
   extension   CDATA #IMPLIED
   ```
   解析入口是 `XmlDocConfigurationProvider.buildHttpMethods()`：
   `Element.getAttribute("http-method")` → 逗号分隔 → 逐个 `HttpMethod.valueOf`。

## 两种限制方式

**方式一：注解**（`@Target({METHOD, TYPE})`，`RUNTIME` 保留）

`@HttpGet` / `@HttpPost` / `@HttpPut` / `@HttpDelete` / `@HttpGetOrPost` / `@AllowedHttpMethod`

```java
@HttpPost
public String save() { return "success"; }
```

**方式二：struts.xml 的 `http-method` 属性**（WW-3717）

```xml
<action name="list" class="..." method="list" http-method="GET">
```

**两者同时用时取交集**（实测 `HttpMethodInterceptor.doIntercept()` 字节码里的
`Set.retainAll`）⇒ 以更严格的为准。

## 拒绝时的两条分支（实测 `rejectRequest()`）

```
badRequestResultName 默认值 = "bad-request"      // 构造器里 ldc "bad-request"
if (ResultResolution.canResolve(invocation, badRequestResultName))
    return badRequestResultName;                  // ① 走自定义 result
else {
    response.setHeader("Allow", 允许方法逗号连接);  // ② 405 分支
    response.sendError(405);
    return "none";
}
```

⇒ **配了名为 `bad-request` 的 result 就走它（不返回 405）；没配才发 405 + `Allow` 头。**
本 demo 用两个 package 把两条分支都覆盖了。

## 启动

```bash
mvn -pl demo-39-http-method jetty:run
```

访问（用不同方法试同一个 URL）：
- http://localhost:8080/demo-39-http-method/list.action —— GET 允许，POST 被拒
- http://localhost:8080/demo-39-http-method/save.action —— POST 允许，GET 被拒
- http://localhost:8080/demo-39-http-method/show.action —— GET 允许，POST 被拒
- http://localhost:8080/demo-39-http-method/toggle.action —— GET / POST 都允许
- http://localhost:8080/demo-39-http-method/strict/list.action —— 405 分支（无 bad-request result）

## 测试

```bash
mvn -pl demo-39-http-method test
```

10 个用例（`HttpMethodActionTest`）：

| 用例 | 期望 |
|---|---|
| `list` + GET | `success` |
| `list` + POST | `bad-request`（走了自定义 result） |
| `save` + POST | `success` |
| `save` + GET | `bad-request` |
| `show` + GET | `success` |
| `show` + POST | `bad-request` |
| `toggle` + GET | `success` |
| `toggle` + POST | `success` |
| `/strict/list` + POST | `none` + 状态码 405 + `Allow` 响应头存在 |
| `/strict/list` + GET | `success`（对照组） |

## 踩坑备忘

1. **XML 属性名是 `http-method`**，写成 `httpMethods` 会静默不生效
   （DTD 校验不过，或属性被忽略）。
2. **用了 `http-method` 就必须换 DTD 声明**为 `struts-7.5.dtd`。
3. **默认 `badRequestResultName` 就是 `"bad-request"`** ⇒ 如果你恰好配了同名 result，
   会走它而**不会**返回 405 —— 排查 405 问题时先确认有没有这个 result。
4. `HttpMethod` 枚举有 **9** 个值（含 `TRACE` / `CONNECT`），
   而 Boot 侧的 `org.apache.struts2.boot.HttpMethods` 只有 **7** 个常量（无 TRACE/CONNECT）。

## 对应文档

参见 `struts2-learn/54-HTTP方法限制.md`
