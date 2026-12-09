# Struts 2 Legacy Demo Parent（Struts 2.5.30）

> ⚠️ **Struts 2.5.x 已 EOL（2023-10-30）**——本父项目仅用于**历史对比与考古**,**严禁**用于新项目或生产环境。
>
> - **官方 EOL 公告**:<https://struts.apache.org/announce-2023#a20231030>
> - **官方 EOL 矩阵**:<https://struts.apache.org/eol-versions.html>
> - **推荐升级路径**:2.5.x → **6.x.x**（平滑过渡）→ **7.5.1**（Jakarta 重构）
> - **EOL 后支持**:官方完全停止安全补丁;可选 HeroDevs NES 商业扩展支持(Apache 不背书)
> - **资源保留**:Maven 工件 / 下载 / Git `support/struts-2-5-x` 分支均永久保留,仅无补丁

**遗留版本**,覆盖 6.0 弃用 + 7.x 移除的插件。

- Struts 版本：2.5.30
- JDK：8
- Servlet API：javax.servlet 4.0
- Tomcat：9.x

## 包含 8 个子模块

- `legacy-demo-01-oval`（OVal 校验，6.0 弃用）
- `legacy-demo-02-embedded-jsp`（嵌入式 JSP，6.0 弃用）
- `legacy-demo-03-osgi`（OSGi 集成，6.0 弃用，**仅配置示例**）
- `legacy-demo-04-plexus`（Plexus IoC，6.0 弃用）
- `legacy-demo-05-portlet`（Portlet 容器，6.0 弃用，**仅配置示例**）
- `legacy-demo-06-portlet-tiles`（Portlet + Tiles，6.0 弃用，**仅配置示例**）
- `legacy-demo-07-dwr`（DWR 远程调用，7.x 移除）
- `legacy-demo-08-pell-multipart`（Pell Multipart，7.x 移除，**仅配置示例**）

## 注意事项

- 此父项目与 `struts2-demo-parent/` **不可混合构建**：不同 Struts 主版本会冲突
- 标"仅配置示例"的 demo 不要求 Web 容器跑通（OSGi/Portlet/Pell 需要额外基础设施）
- 由于 2.5.30 的 Servlet API 是 javax.servlet，部署到 Tomcat 9.x（不要用 Tomcat 10+）

## 编译

```bash
mvn install -DskipTests
```

部署：把 `legacy-demo-XX/target/*.war` 拷到 Tomcat 9.x 的 `webapps/`。