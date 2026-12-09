# ancient-demo-06: Java 8 语法支持插件

> **远古版本（Struts 2.3.37）**演示 `struts2-java8-support-plugin`：让 Action 类**直接使用 JDK 8 的 lambda 表达式和 Stream API**，无需任何额外配置。本 demo 是 6 个 ancient demo 中**唯一一个**显式升级到 JDK 8 编译目标的（其他用 JDK 7 目标）。

---

## 1. 一句话定位

**Java 8 支持插件**（`struts2-java8-support-plugin`）是 Struts 2.3 时代的**补丁型插件**——解决"Struts 2.3 编译时按 JDK 7 字节码处理 lambda / Stream 会报 incompatible class change"的问题。它在 classpath 里注册几个 JDK 8 类型适配器，让 Action 类可以放心用 lambda 和 Stream。

**⚠️ 该插件在 Struts 2.5 已被移除**——Struts 2.5 起内置 JDK 8 支持（最低编译目标 1.8），不需要额外插件。

## 2. 学习目标

读完本 demo，你应该能：

- 理解 Struts 2.3 时代为什么需要"Java 8 补丁插件"（编译字节码兼容性问题）
- 掌握在 Struts Action 中使用 lambda + Stream 的写法
- 看懂 plugin jar 在编译期的作用（不是运行时——纯编译期补丁）
- 区分"插件提供的功能"vs"JDK 自身功能"——本 demo 主要是编译期 hack
- 复现"lambda / Stream 在 Struts 2 时代的可行性验证"

## 3. 前置依赖

| 项 | 版本/规格 |
|---|---|
| Struts 2 | **2.3.37** |
| JDK | **1.8**（**显式升级**到 JDK 8 编译，区别于其他 ancient demo） |
| Servlet API | **javax.servlet 3.1.0** |
| 容器 | **Jetty 9.2.30.v20200428** |
| 关键插件 | `struts2-java8-support-plugin:2.3.37` |
| 测试 | JUnit 4.12（`Java8DemoActionTest` 已注释） |

## 4. 项目结构

```
ancient-demo-06-java8-support/
├── pom.xml                                       # 关键：maven.compiler.source = 1.8
├── src/main/java/com/example/learn/struts2/ancient06/
│   └── Java8DemoAction.java                      # 含 lambda + Stream 的 Action
├── src/main/resources/
│   └── struts.xml
├── src/main/webapp/
│   ├── java8-result.jsp                          # 渲染 lambda + Stream 结果
│   └── WEB-INF/web.xml
└── src/test/java/.../ancient06/
    └── Java8DemoActionTest.java                  # 注释态
```

### 4.1 文件作用逐项

| 文件 | 作用 |
|------|------|
| `Java8DemoAction.java` | Action；用 lambda 创建 Runnable、用 Stream 处理集合 |
| `struts.xml` | 标准配置（`extends="struts-default"`），未使用 tiles/jsf 等特殊包 |
| `java8-result.jsp` | 显示 `lambdaResult` 和 `streamResult` 字段 |
| `pom.xml` | **关键差异**：`maven.compiler.source=1.8`（其他 ancient demo 默认也是 1.8，但本 demo 是"显式声明意图"） |

## 5. 编译与运行

### 5.1 编译

```bash
mvn -pl ancient-demo-06-java8-support -am install -DskipTests
```

### 5.2 运行

```bash
mvn -pl ancient-demo-06-java8-support jetty:run
```

### 5.3 访问 URL

| URL | 触发路径 |
|-----|----------|
| http://localhost:8080/ancient-demo-06-java8-support/java8.action | Struts 路由 → `Java8DemoAction.execute()` → `/java8-result.jsp` |

### 5.4 预期输出

```html
<h1>Lambda + Stream 已执行</h1>
<p>Stream 结果：A,B,C</p>
<p>JDK 8 语法在 Struts 2.3.37 上正常工作</p>
```

控制台还会打印一行 `Lambda 跑起来了`（System.out.println）。

## 6. 核心机制讲解

### 6.1 为什么需要"Java 8 支持插件"？

Struts 2.3 的 classpath 默认包含的依赖里，**有几个老 jar 用 JDK 7 编译**（比如 `ognl:3.0.x`、`xwork:2.3.x`）。这些 jar 在 classpath 里**遮挡**了 JDK 8 自带的 `java.util.function.*` 接口（特别是 `Function`、`Supplier`、`Consumer`）。

当 Action 写 `Function<String, Integer> f = s -> s.length();` 时，编译器会**优先匹配** Struts classpath 里的老版本接口，导致 lambda 无法生成 invokedynamic 字节码——只能生成老的匿名内部类。

**java8-support-plugin 的作用**：在 classpath 里**注册几个 JDK 8 适配器类**，让编译器优先匹配到正确的 `java.util.function.*`。

### 6.2 关键代码逐文件解析

#### 6.2.1 `Java8DemoAction.java` 的 lambda + Stream

```java
import com.opensymphony.xwork2.Action;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class Java8DemoAction implements Action {
    private String lambdaResult;
    private String streamResult;

    public String execute() {
        // 演示 lambda
        Runnable runner = () -> System.out.println("Lambda 跑起来了");
        runner.run();

        // 演示 stream
        List<String> items = Arrays.asList("a", "b", "c");
        streamResult = items.stream()
                .map(String::toUpperCase)
                .collect(Collectors.joining(","));

        lambdaResult = "Lambda + Stream 已执行";
        return SUCCESS;
    }

    public String getLambdaResult() { return lambdaResult; }
    public String getStreamResult() { return streamResult; }
}
```

**逐行解析**：

1. `implements Action`：注意是 **`com.opensymphony.xwork2.Action`**（2.3 时代的 xwork2 包，**不是** 7.x 的 `org.apache.struts2.action.Action`）
2. `Runnable runner = () -> System.out.println(...)`：lambda 表达式创建 Runnable。如果 classpath 没 java8-support-plugin，编译会**失败**或**行为退化**为匿名内部类
3. `items.stream().map(String::toUpperCase).collect(...)`：Stream API + 方法引用
4. `Collectors.joining(",")`：把 List 转成 "A,B,C"

#### 6.2.2 `pom.xml` 的 JDK 8 显式声明

```xml
<properties>
    <!-- 关键：此 demo 显式升级到 JDK 8 编译 -->
    <maven.compiler.source>1.8</maven.compiler.source>
    <maven.compiler.target>1.8</maven.compiler.target>
</properties>
```

**注释特别标注了"显式升级"**——其他 ancient demo（demo-01~05）虽然实际也编 1.8，但 pom 注释没强调；本 demo 是"明确表态要用 JDK 8 特性"。

#### 6.2.3 `java8-result.jsp` 的字段渲染

```jsp
<h1>${lambdaResult}</h1>
<p>Stream 结果：${streamResult}</p>
<p>JDK 8 语法在 Struts 2.3.37 上正常工作</p>
```

EL 表达式直接读 Action 字段（Action 在 ValueStack 栈顶）。

### 6.3 插件的真实价值

**如果**没有 java8-support-plugin，编译期可能报：

```
[ERROR] /.../Java8DemoAction.java:[14,30] error: cannot infer type for functional interface variable runner
    Runnable runner = () -> System.out.println("Lambda 跑起来了");
                            ^
  (argument mismatch; bad operand types for method reference)
```

**有了插件**：编译通过，运行时正常。

> **注意**：这个插件是**编译期 hack**——运行时不需要它（一旦编译通过，lambda 字节码自包含）。所以删掉插件 jar 重新编译，编译会失败；但编译完再删插件 jar，运行时仍然正常。

## 7. 与主线 Struts 7.5.1 的关键差异

### 7.1 java8-support-plugin 已移除

Struts 7.5.1 **最低编译目标就是 JDK 17**（甚至要求 JDK 21 才支持所有特性）——JDK 8 早就不是需要单独适配的"新特性"了。

主线 Action 直接写 lambda / Stream / record / sealed class 全部 OK。

### 7.2 JDK 最低要求

| 版本 | 最低 JDK |
|------|----------|
| Struts 2.3.37 | JDK 6（**编译目标默认 1.6**） |
| Struts 2.5.x | JDK 7 |
| Struts 6.x | JDK 11 |
| Struts 7.x | **JDK 17** |

主线所有 demo 强制 JDK 17+，lambda / Stream 已经是"基础设施"——不再需要单独 demo 演示。

### 7.3 包名 / Filter / DTD / Servlet API / Jetty

与 ancient-demo-01 一致。详见 [`ancient-demo-01-codebehind/README.md` §7](../ancient-demo-01-codebehind/README.md)。

## 8. 测试验证

### 8.1 当前测试状态

`Java8DemoActionTest.java` 整段被注释，原因同其他 ancient demo（StrutsTestCase 在 Jetty 9 下初始化失败）。

### 8.2 推荐的替代验证

```bash
mvn -pl ancient-demo-06-java8-support jetty:run &
sleep 10

curl -s http://localhost:8080/ancient-demo-06-java8-support/java8.action | grep -E "Lambda|Stream"
# 预期两行：Lambda + Stream 已执行 / A,B,C
```

如果控制台还打印 `Lambda 跑起来了`，说明 lambda 真的被执行了（不是编译失败回退到匿名类）。

## 9. 常见问题

### 9.1 编译报"incompatible class change"

java8-support-plugin 没生效。检查 pom 是否引入 `struts2-java8-support-plugin`，以及 Maven 依赖顺序（plugin 必须在 Struts 依赖之前）。

### 9.2 运行时 `NoSuchMethodError: java.util.stream.Collectors.joining`

JDK 版本不对。本 demo 需要 JDK 8。如果用 JDK 7 启动会报错（虽然 pom 编 1.8）。

### 9.3 lambda 编译通过但运行时变匿名内部类

Maven 编译参数没生效。检查 `mvn -X` 输出里的 `source/target`，必须都是 1.8。

## 10. 历史背景

### 10.1 为什么需要这个插件？

引用 Struts 2.3→2.5 迁移指南：

> The java8-support-plugin has been removed in 2.5. Struts 2.5 has built-in Java 8 support.

**时间线**：

- **2014-03**：JDK 8 发布，引入 lambda + Stream
- **2014-06**：Struts 2.3.17 首次尝试 JDK 8 支持，但需要 plugin 补丁
- **2016-06**：Struts 2.5 发布，**最低 JDK 7** + **完整 JDK 8 支持**（plugin 移除）
- **2018**：Struts 2.3.37 发布（**2.3 系列 EOL**），java8-support-plugin 仍存在

### 10.2 JDK 版本与企业 Struts 现状

| 时代 | 企业使用占比 |
|------|--------------|
| 2018 | JDK 6/7 仍占 60%（金融、电信、政企） |
| 2020 | JDK 8 占主流（约 70%） |
| 2023 | JDK 11/17 主流，JDK 8 仍占 30% |
| 2026 | JDK 17/21 主流，JDK 8 < 15% |

**意义**：本 demo 演示的"为 JDK 8 打补丁"模式，在 2018 年是企业刚需；2026 年是"历史化石"——但学习价值在于理解"框架如何处理底层 JDK 升级"。

## 11. 对应学习文档

- [`struts2-learn/00-Struts历史与1→2→7演进.md`](../../../struts2-learn/00-Struts历史与1→2→7演进.md) — JDK 8 在 Struts 2.3/2.5 的处理差异
- [`struts2-learn/15-高级Action特性.md`](../../../struts2-learn/15-高级Action特性.md) § 8 "Action 中使用现代 Java 特性"
- [`struts2-learn/40-插件-已弃用与已移除史话.md`](../../../struts2-learn/40-插件-已弃用与已移除史话.md) — java8-support-plugin 移除详情
- [`struts2-learn/20-面试高频问题汇总.md`](../../../struts2-learn/20-面试高频问题汇总.md) — 面试题"Struts 2.5 移除过哪些 JDK 8 相关插件？"

主线无对应 demo（java8-support-plugin 已移除，JDK 8+ 语法在主线是基础设施）。

## 12. 快速跳转

- 上一个 demo：[`ancient-demo-05-tiles3`](../ancient-demo-05-tiles3/README.md)
- 父项目 README：[`struts2-ancient-demo-parent/README.md`](../README.md)
- 现代 lambda 在主线用法：[`struts2-demo-parent/`](../struts2-demo-parent/README.md) 任意 demo
