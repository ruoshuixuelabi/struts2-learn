# Demo 11: 文件上传与下载（Struts 7.5.1）

演示 Struts 2.x 文件上传（`actionFileUpload` 拦截器，7.x 推荐新名）+ 文件下载（`stream` Result）。

## 启动

```bash
mvn -pl demo-11-upload jetty:run
```

测试 URL：

- http://localhost:8080/demo-11-upload/index.action （上传表单）
- http://localhost:8080/demo-11-upload/download.action?fileName=hello.txt （下载示例文件，target/hello.txt 已预置）

## 文件清单

- `UploadAction.java`：**Struts 7.x 新模式** —— 实现 `UploadedFilesAware` 接口，拦截器回调 `withUploadedFiles(List<UploadedFile>)` 直接送达文件列表；只有 1 个字段 `upload`（`UploadedFile` 类型），文件名/MIME/大小都在 `UploadedFile` 对象上自带
- `DownloadAction.java`：提供 `InputStream` getter，配合 `<result type="stream">`
- `struts.xml`：声明 actionFileUpload 拦截器 + 全局大小/类型常量 + stream result
- `web.xml`：注册 `StrutsPrepareAndExecuteFilter`
- `index.jsp`：上传表单（`enctype="multipart/form-data"`）
- `upload-success.jsp`：上传成功页（展示文件名、MIME、保存路径）
- `upload-error.jsp`：上传失败回退页（对应 result name="input"）
- `WEB-INF/uploads/hello.txt`：示例下载文件
- `UploadActionTest.java`：JUnit 5 + struts2-junit-plugin 单元测试

## 对应文档

参见 `struts2-learn/12-文件上传与下载.md`

## 7.x 关键点

- **新 API**：`actionFileUpload` 拦截器支持回调模式 `UploadedFilesAware#withUploadedFiles(List<UploadedFile>)`，无需 3 字段 setter，文件名/MIME/大小由 `UploadedFile` 对象自带
- **拦截器名**：`actionFileUpload`（2.x 的 `fileUpload` 是其兼容别名）
- **配置常量**：`struts.multipart.maxSize` / `struts.multipart.allowedTypes` / `struts.multipart.maxFiles`（7.3.0+） / `struts.multipart.maxParameterCount`（7.3.0+）——**注意：官方所有 multipart 全局常量都在 `struts.multipart.*` 命名空间，`struts.actionFileUpload.maxSize` 这种写法不是官方常量名，会被静默忽略，全局限制形同虚设**
- **不再需要 `@StrutsParameter`**：新模式用回调传文件，不是 setter 注入，参数拦截器不涉及，因此无需注解