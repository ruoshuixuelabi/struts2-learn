# Demo 40: OGNL 精确大小写匹配 与 `@StrutsParameter` 强制

演示 Struts 7.5.x 的两处收紧：**OGNL 3.4.17 的精确大小写匹配**（WW-5837）与
**`@StrutsParameter` 的强制要求**（WW-5698 / 5709 / 5758 / 5759 / 5820 / 5829）。

## 只演示「实测可验证」的行为

本 demo **刻意不断言**官方 7.5.0 版本说明里 WW-5838 提到的
「默认排除 `java.beans` / `java.lang.reflect` / `java.lang.invoke`」——
因为**实测不成立**（详见下）。

## ① OGNL 精确大小写匹配（WW-5837）

**实测对照**（同一份测试，只换 `-Dstruts.version`）：

| 表达式 | 7.3.0 | 7.5.1 |
|---|---|---|
| `'abc'.toUpperCase` | `ABC` | `ABC` |
| **`'abc'.TOUPPERCASE`** | **`ABC`**（大小写不敏感，命中 getter） | **`null`**（精确匹配，未命中） |
| `'abc'.toUpperCase()` | `ABC` | `ABC` |
| `'abc'.TOUPPERCASE()` | `null` | `null` |

⇒ **只有「属性式访问」（不带括号）这条路径变了**；「方法式调用」（带括号）两版都是 `null`。

> 实践影响：属性名写错大小写，**不再静默命中**，而是返回 `null` ——
> 升级后如果某个页面突然取值为空，先查属性名的大小写。

## ② `@StrutsParameter` 强制

`struts.parameters.requireAnnotations=true` 时，只有标注了 `@StrutsParameter`
的 setter 才会被参数绑定调用。

本 demo 的 `StrictAction`：

- `setName(String)` —— **有** `@StrutsParameter` ⇒ 参数绑定生效
- `setNote(String)` —— **没有** ⇒ 不绑定

> ⚠️ `@StrutsParameter` 的包名是 `org.apache.struts2.interceptor.parameter.StrutsParameter`
> （**不是** `org.apache.struts2.convention.annotation.StrutsParameter` —— 后者不存在），
> `@Target({METHOD, FIELD})`，`RUNTIME` 保留。

## ⚠️ 关于「OGNL 默认排除三个包」（WW-5838）—— 实测不成立

官方版本说明写「默认排除 `java.beans` / `java.lang.reflect` / `java.lang.invoke`」。
**在 Struts 7.5.1 的真实运行时实测，三个包都可以正常访问**：

| 表达式 | 实测结果 |
|---|---|
| `@java.beans.PropertyEditor@class` | `OK interface java.beans.PropertyEditor` |
| `@java.lang.invoke.MethodHandles@class` | `OK class java.lang.invoke.MethodHandles` |
| `@java.lang.reflect.Method@class` | `OK class java.lang.reflect.Method` |
| `@java.lang.Runtime@class` | `OK class java.lang.Runtime` |

加上 `struts.allowed.namespace.names` 白名单后结果**完全不变**。
字节码层面也找不到落点：把 `struts2-core-7.5.1.jar` 与 `ognl-3.4.17.jar` 全量解包后
grep `java.lang.invoke` ⇒ **0 命中**；`SecurityMemberAccessConfig.excludedPackageNames`
的默认值是 `emptySet()`。

⇒ **教程不写这条断言。** 这类「官方措辞 vs 实测」的差异正是本教程想教给读者的东西。

## 启动

```bash
mvn -pl demo-40-ognl-strict jetty:run
```

访问：http://localhost:8080/demo-40-ognl-strict/strict.action?name=alice&note=hello

页面会显示 `name = alice`（绑定了）、`note = `（没绑定）。

## 测试

```bash
mvn -pl demo-40-ognl-strict test
```

5 个用例（`OgnlStrictTest`）。

## 踩坑备忘

1. **共享测试基类把 `struts.parameters.requireAnnotations` 硬编码成 `false`**
   （`StrutsJUnit5Test` 里 `dispatcherInitParams.putIfAbsent(..., "false")`）
   ⇒ 其余 36 个 demo 跑的都是「关闭注解检查」模式，
   §3.3 里那 8 张 `@StrutsParameter` 收紧票据在它们身上**全是哑的**。
2. **在自己的 struts.xml 里写 `<constant>` 盖不住它** —— 实测 Dispatcher 的
   **initParam 优先级高于 XML 常量**，写了也没用。
   ⇒ 必须覆写基类新加的钩子：
   ```java
   @Override
   protected void customizeDispatcherInitParams(Map<String, String> params) {
       params.put("struts.parameters.requireAnnotations", "true");
   }
   ```

## 对应文档

参见 `struts2-learn/55-OGNL与StrutsParameter收紧.md`
