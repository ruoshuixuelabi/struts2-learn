<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="s" uri="/struts-tags" %>
<html>
<head><title>Demo 38 - 资源隔离拦截器</title></head>
<body>
<h1>资源隔离拦截器（coep / coop / fetchMetadata）</h1>
<p>消息：<s:property value="message"/></p>
<p>浏览器开发者工具 → Network → Response Headers 应能看到
   <code>Cross-Origin-Embedder-Policy</code> 与
   <code>Cross-Origin-Opener-Policy</code> 两个响应头。</p>
</body>
</html>
