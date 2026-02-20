package org.sk.sksite.util;

import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import okio.BufferedSource;
import org.sk.sksite.Api;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * 纯异步 OkHttp HTTP 工具类（带详细日志 + 流式输出支持）
 * 所有操作均为异步，通过回调返回结果
 * 自动打印请求链接、请求体、响应内容
 */
@Slf4j
@Component
public class AsyncHttpUtil implements DisposableBean {

    private final OkHttpClient client;
    private final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");
    private final MediaType FORM_MEDIA_TYPE = MediaType.parse("application/x-www-form-urlencoded; charset=utf-8");
    private final MediaType SSE_MEDIA_TYPE = MediaType.parse("text/event-stream");

    public AsyncHttpUtil() {
        this(30, 30, 30);
    }

    public AsyncHttpUtil(long connectTimeout, long readTimeout, long writeTimeout) {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(connectTimeout, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.SECONDS)  // 流式读取不设超时
                .writeTimeout(writeTimeout, TimeUnit.SECONDS)
                .connectionPool(new ConnectionPool(10, 5, TimeUnit.MINUTES))
                .retryOnConnectionFailure(true)
                .followRedirects(true)
                .followSslRedirects(true)
                .protocols(Collections.singletonList(Protocol.HTTP_1_1))
                .connectionSpecs(Arrays.asList(
                        // 1. 自定义 TLS 配置（用于 HTTPS）
                        new ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
                                .tlsVersions(TlsVersion.TLS_1_2)
                                .build(),
                        // 2. 兼容 TLS（备用）
                        ConnectionSpec.COMPATIBLE_TLS,
                        // 3. 明文 HTTP（用于本地 http://127.0.0.1）
                        ConnectionSpec.CLEARTEXT
                ))
                .build();
    }
// ==================== 文件上传方法（支持本地文件或URL）====================

    /**
     * 通过文件上传方式调用 SauceNAO（使用临时文件，避免内存占用过大）
     * 支持本地文件路径或 HTTP URL（自动处理 URL 编码）
     *
     * @param apiUrl     SauceNAO API 地址（包含 api_key 等参数）
     * @param fileSource 文件路径或 URL（支持编码后的 URL）
     * @param isUrl      true 表示 fileSource 是 URL，false 表示本地文件路径
     * @param onResponse 成功回调
     * @param onError    错误回调
     */
    public void uploadFile(String apiUrl,
                           String fileSource,
                           boolean isUrl,
                           Consumer<HttpResponse> onResponse,
                           @Nullable Consumer<Throwable> onError) {

        java.nio.file.Path tempFile = null;

        try {
            final java.nio.file.Path uploadFile;
            final String fileName;

            if (isUrl) {
                // 解码 URL（如果被编码了）
                String decodedUrl = fileSource;
                if (fileSource.contains("%3A") || fileSource.contains("%2F")) {
                    decodedUrl = java.net.URLDecoder.decode(fileSource, StandardCharsets.UTF_8);
                }
                final String finalUrl = decodedUrl;

                log.info("正在下载文件到临时目录: {}", finalUrl.substring(0, Math.min(80, finalUrl.length())));

                // 创建临时文件
                String extension = getExtensionFromUrl(finalUrl);
                tempFile = java.nio.file.Files.createTempFile("saucenao_", "." + extension);

                // 下载到临时文件（使用流式下载，避免内存溢出）
                Request downloadRequest = new Request.Builder()
                        .url(finalUrl)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                        .build();

                try (Response response = client.newCall(downloadRequest).execute()) {
                    if (!response.isSuccessful()) {
                        throw new IOException("下载文件失败: HTTP " + response.code());
                    }

                    ResponseBody body = response.body();
                    if (body == null) {
                        throw new IOException("下载文件失败: 空响应体");
                    }

                    // 流式写入临时文件
                    try (InputStream is = body.byteStream()) {
                        java.nio.file.Files.copy(is, tempFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    }

                    log.info("文件下载完成: {}, 大小: {} bytes", tempFile.getFileName(),
                            java.nio.file.Files.size(tempFile));
                }

                uploadFile = tempFile;
                fileName = getFileNameFromUrl(finalUrl);

            } else {
                // 本地文件直接使用
                uploadFile = java.nio.file.Paths.get(fileSource);
                fileName = uploadFile.getFileName().toString();
            }

            get(Api.photo_search(fileName, 999, 2, 3), new Consumer<HttpResponse>() {
                @Override
                public void accept(HttpResponse httpResponse) {
                    onResponse.accept(httpResponse);
                }
            });

        } catch (Exception e) {
            log.error("文件上传准备失败: {}", e.getMessage(), e);
            if (onError != null) {
                onError.accept(e);
            }
        } finally {
            // 清理临时文件（延迟清理，确保上传完成后再删除）
            if (tempFile != null) {
                final java.nio.file.Path fileToDelete = tempFile;
                // 使用守护线程延迟删除，给上传留出时间
                java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
                    Thread t = new Thread(r);
                    t.setDaemon(true);
                    return t;
                }).schedule(() -> {
                    try {
                        java.nio.file.Files.deleteIfExists(fileToDelete);
                        log.debug("临时文件已删除: {}", fileToDelete);
                    } catch (IOException e) {
                        log.warn("删除临时文件失败: {}", fileToDelete, e);
                    }
                }, 30, java.util.concurrent.TimeUnit.SECONDS);
            }
        }
    }

    /**
     * 从 URL 提取文件扩展名
     */
    private String getExtensionFromUrl(String url) {
        String path = url;
        int queryIndex = path.indexOf('?');
        if (queryIndex > 0) {
            path = path.substring(0, queryIndex);
        }
        int lastDot = path.lastIndexOf('.');
        if (lastDot > 0 && lastDot > path.lastIndexOf('/')) {
            String ext = path.substring(lastDot + 1).toLowerCase();
            // 限制常见图片格式
            if (Arrays.asList("jpg", "jpeg", "png", "gif", "bmp", "webp").contains(ext)) {
                return ext;
            }
        }
        return "jpg"; // 默认扩展名
    }

    /**
     * 从 URL 提取文件名
     */
    private String getFileNameFromUrl(String url) {
        String path = url;
        int queryIndex = path.indexOf('?');
        if (queryIndex > 0) {
            path = path.substring(0, queryIndex);
        }
        int lastSlash = path.lastIndexOf('/');
        String fileName = lastSlash > 0 ? path.substring(lastSlash + 1) : "image.jpg";
        if (!fileName.contains(".")) {
            fileName += ".jpg";
        }
        return fileName;
    }

    /**
     * 简化版：上传文件到 SauceNAO（自动处理 URL 或本地路径）
     */
    public void uploadToSauceNAO(
                                 String fileSource,
                                 Consumer<HttpResponse> onResponse,
                                 @Nullable Consumer<Throwable> onError) {

        // 构建 SauceNAO API URL（使用 HTTP 避免 TLS 问题，如果 HTTPS 失败可以试试 HTTP）
//        String apiUrl = String.format(
//                "https://saucenao.com/search.php?output_type=2&numres=3&db=999&api_key=%s",
//                apiKey
//        );
//
//        uploadFile(apiUrl, fileSource, isUrl,  onResponse, onError);
        get(Api.photo_search(fileSource, 999, 2, 3), new Consumer<HttpResponse>() {
            @Override
            public void accept(HttpResponse httpResponse) {
                onResponse.accept(httpResponse);
            }
        });

    }
    /**
     * 使用 GET 方式调用 SauceNAO（通过 url 查询参数传递图片链接）
     * 针对 SauceNAO 的特殊优化，解决 Connection reset 问题
     *
     * @param apiKey     SauceNAO API Key
     * @param imageUrl   图片 URL（需要识别原图的网络地址）
     * @param onResponse 成功回调
     * @param onError    错误回调
     */
    public void searchByUrl(String apiKey,
                            String imageUrl,
                            Consumer<HttpResponse> onResponse,
                            @Nullable Consumer<Throwable> onError) {

        try {
            // 确保 imageUrl 是编码后的（SauceNAO 要求 url 参数编码）
            String encodedImageUrl = imageUrl;
            if (!imageUrl.startsWith("http%3A") && !imageUrl.startsWith("https%3A")) {
                encodedImageUrl = java.net.URLEncoder.encode(imageUrl, StandardCharsets.UTF_8);
            }

            // 构建 SauceNAO API URL
            String apiUrl = String.format(
                    "https://saucenao.com/search.php?api_key=%s&url=%s&DB=999&output_type=2&numres=3",
                    apiKey,
                    encodedImageUrl
            );

            // 关键：创建专门的 client 配置，避免 Connection reset
            OkHttpClient saucenaoClient = new OkHttpClient.Builder()
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    // 强制使用 HTTP/1.1，禁用 HTTP/2
                    .protocols(Collections.singletonList(Protocol.HTTP_1_1))
                    // 使用兼容的 TLS 配置
                    .connectionSpecs(Arrays.asList(
                            ConnectionSpec.COMPATIBLE_TLS,
                            ConnectionSpec.CLEARTEXT
                    ))
                    // 重试策略
                    .retryOnConnectionFailure(true)
                    .build();

            Request request = new Request.Builder()
                    .url(apiUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    .header("Accept", "application/json")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .header("Referer", "https://saucenao.com/")
                    .get()
                    .build();

            logRequest(request, null);

            // 使用专门的 client 执行
            saucenaoClient.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    logError(request, e);
                    if (onError != null) onError.accept(e);
                }

                @Override
                public void onResponse(Call call, Response response) {
                    HttpResponse result = new HttpResponse();
                    result.setCode(response.code());
                    result.setMessage(response.message());
                    result.setHeaders(response.headers().toMultimap());
                    result.setSuccessful(response.isSuccessful());

                    String errorMsg = null;
                    try (ResponseBody body = response.body()) {
                        if (body != null) {
                            byte[] bytes = body.bytes();
                            result.setBytes(bytes);
                            result.setBody(new String(bytes, StandardCharsets.UTF_8));
                        }
                    } catch (IOException e) {
                        errorMsg = "读取响应体失败: " + e.getMessage();
                    }

                    logResponse(response, result, errorMsg);

                    if (errorMsg != null && onError != null) {
                        onError.accept(new IOException(errorMsg));
                        return;
                    }

                    onResponse.accept(result);

                    // 清理连接池
                    saucenaoClient.connectionPool().evictAll();
                }
            });

        } catch (Exception e) {
            log.error("SauceNAO 请求准备失败", e);
            if (onError != null) onError.accept(e);
        }
    }
    // ==================== GET 方法（回调方式）====================

    public void get(String url, Consumer<HttpResponse> onResponse) {
        get(url, null, null, onResponse, null);
    }

    public void get(String url, @Nullable Map<String, String> headers, Consumer<HttpResponse> onResponse) {
        get(url, headers, null, onResponse, null);
    }

    public void get(String url,
                    @Nullable Map<String, String> headers,
                    @Nullable Object tag,
                    Consumer<HttpResponse> onResponse,
                    @Nullable Consumer<Throwable> onError) {
        Request.Builder builder = new Request.Builder().url(url).get();
        if (headers != null) headers.forEach(builder::header);
        if (tag != null) builder.tag(tag);
        Request request = builder.build();
        logRequest(request, null);
        executeAsync(request, onResponse, onError);
    }
    // ==================== 带代理的 GET 方法 ====================

    /**
     * 使用代理的 GET 请求（独立方法）
     * 解决 SauceNAO 等网站的连接问题
     *
     * @param url          请求地址
     * @param headers      请求头
     * @param proxyHost    代理主机（如 "127.0.0.1"）
     * @param proxyPort    代理端口（如 10080）
     * @param onResponse   成功回调
     * @param onError      错误回调
     */
    public void getWithProxy(String url,
                             @Nullable Map<String, String> headers,
                             String proxyHost,
                             int proxyPort,
                             Consumer<HttpResponse> onResponse,
                             @Nullable Consumer<Throwable> onError) {

        // 创建带代理的独立 client
        OkHttpClient proxiedClient = createProxiedClient(proxyHost, proxyPort);

        Request.Builder builder = new Request.Builder().url(url).get();
        if (headers != null) headers.forEach(builder::header);

        // 默认添加 User-Agent（SauceNAO 需要）
        if (headers == null || !headers.containsKey("User-Agent")) {
            builder.header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
        }

        Request request = builder.build();
        logRequest(request, null);
        log.info("使用代理: {}:{}", proxyHost, proxyPort);

        // 使用带代理的 client 执行
        executeWithClient(proxiedClient, request, onResponse, onError);
    }

    /**
     * 简化版：带代理的 GET（自动使用系统代理或指定代理）
     */
    public void getWithProxy(String url,
                             String proxyHost,
                             int proxyPort,
                             Consumer<HttpResponse> onResponse,
                             @Nullable Consumer<Throwable> onError) {
        getWithProxy(url, null, proxyHost, proxyPort, onResponse, onError);
    }
    /**
     * 同步下载 SauceNAO 缩略图并转为 Base64（阻塞式）
     *
     * @param thumbnailUrl SauceNAO 返回的 thumbnail URL
     * @param proxyHost    代理主机
     * @param proxyPort    代理端口
     * @return Base64 字符串（带 data URI 前缀）
     * @throws IOException 下载或编码失败时抛出
     */
    public String downloadThumbnailAsBase64Sync(String thumbnailUrl,
                                                String proxyHost,
                                                int proxyPort) throws IOException {


        // 创建带代理的同步 client
        OkHttpClient syncClient = createProxiedClient(proxyHost, proxyPort);

        Request request = new Request.Builder()
                .url(thumbnailUrl)
                .get()
                .build();

        log.info("同步下载缩略图: {}", thumbnailUrl.substring(0, Math.min(60, thumbnailUrl.length())));

        try (Response response = syncClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("下载缩略图失败: HTTP " + response.code());
            }

            ResponseBody body = response.body();
            if (body == null) {
                throw new IOException("响应体为空");
            }

            byte[] imageBytes = body.bytes();
            String base64 = java.util.Base64.getEncoder().encodeToString(imageBytes);
            String mimeType = getMimeTypeFromBytes(imageBytes);
            String dataUri = "data:" + mimeType + ";base64," + base64;

            log.info("缩略图下载完成: {} bytes -> Base64 {} chars", imageBytes.length, base64.length());

            // 清理连接池
            syncClient.connectionPool().evictAll();

            return dataUri;
        }
    }
    /**
     * 根据图片字节判断 MIME 类型
     */
    private String getMimeTypeFromBytes(byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return "image/jpeg";
        }

        // 检查文件头（Magic Number）
        int header = ((bytes[0] & 0xFF) << 24) | ((bytes[1] & 0xFF) << 16)
                | ((bytes[2] & 0xFF) << 8) | (bytes[3] & 0xFF);

        switch (header) {
            case 0x89504E47:  // PNG: 89 50 4E 47
                return "image/png";
            case 0x47494638:  // GIF: 47 49 46 38
                return "image/gif";
            case 0x52494646:  // WEBP: RIFF
                return "image/webp";
            case 0x424D:      // BMP: BM
                return "image/bmp";
            default:
                // JPEG: FF D8 FF
                if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8) {
                    return "image/jpeg";
                }
                return "image/jpeg"; // 默认
        }
    }

    /**
     * 创建带代理的 OkHttpClient
     */
    private OkHttpClient createProxiedClient(String proxyHost, int proxyPort) {
        java.net.Proxy proxy = new java.net.Proxy(
                java.net.Proxy.Type.HTTP,
                new java.net.InetSocketAddress(proxyHost, proxyPort)
        );

        return new OkHttpClient.Builder()
                .proxy(proxy)
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .protocols(Collections.singletonList(Protocol.HTTP_1_1))
                .connectionSpecs(Arrays.asList(
                        ConnectionSpec.COMPATIBLE_TLS,
                        ConnectionSpec.CLEARTEXT
                ))
                .retryOnConnectionFailure(true)
                .followRedirects(true)
                .followSslRedirects(true)
                .build();
    }

    /**
     * 使用指定的 Client 执行请求（不共享默认 client 的连接池）
     */
    private void executeWithClient(OkHttpClient client,
                                   Request request,
                                   Consumer<HttpResponse> onResponse,
                                   @Nullable Consumer<Throwable> onError) {

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                logError(request, e);
                if (onError != null) onError.accept(e);
                // 请求完成后清理连接池
                client.connectionPool().evictAll();
            }

            @Override
            public void onResponse(Call call, Response response) {
                HttpResponse result = new HttpResponse();
                result.setCode(response.code());
                result.setMessage(response.message());
                result.setHeaders(response.headers().toMultimap());
                result.setSuccessful(response.isSuccessful());

                String errorMsg = null;
                try (ResponseBody body = response.body()) {
                    if (body != null) {
                        byte[] bytes = body.bytes();
                        result.setBytes(bytes);
                        result.setBody(new String(bytes, StandardCharsets.UTF_8));
                    }
                } catch (IOException e) {
                    errorMsg = "读取响应体失败: " + e.getMessage();
                }

                logResponse(response, result, errorMsg);

                if (errorMsg != null && onError != null) {
                    onError.accept(new IOException(errorMsg));
                } else {
                    onResponse.accept(result);
                }

                // 请求完成后清理连接池，避免资源泄漏
                client.connectionPool().evictAll();
            }
        });
    }

// ==================== 系统代理自动检测 ====================

    /**
     * 获取系统 HTTP 代理（等效于 Python urllib.getproxies()）
     */
    @Nullable
    public static String getSystemHttpProxy() {
        // 1. 检查系统属性（-Dhttp.proxyHost=127.0.0.1 -Dhttp.proxyPort=10080）
        String host = System.getProperty("http.proxyHost");
        String port = System.getProperty("http.proxyPort");

        if (host != null && !host.isEmpty()) {
            return host + ":" + (port != null ? port : "80");
        }

        // 2. 检查环境变量（Linux/Mac: http_proxy, Windows: HTTP_PROXY）
        String envProxy = System.getenv("http_proxy");
        if (envProxy == null) {
            envProxy = System.getenv("HTTP_PROXY");
        }

        if (envProxy != null && !envProxy.isEmpty()) {
            // 提取 host:port（去掉 http:// 前缀）
            if (envProxy.startsWith("http://")) {
                envProxy = envProxy.substring(7);
            }
            return envProxy;
        }

        return null;
    }



    // ==================== POST JSON 方法（回调方式）====================

    public void postJson(String url, String json, Consumer<HttpResponse> onResponse) {
        postJson(url, json, null, null, onResponse, null);
    }

    public void postJson(String url, String json, @Nullable Map<String, String> headers, Consumer<HttpResponse> onResponse) {
        postJson(url, json, headers, null, onResponse, null);
    }

    public void postJson(String url,
                         String json,
                         @Nullable Map<String, String> headers,
                         @Nullable Object tag,
                         Consumer<HttpResponse> onResponse,
                         @Nullable Consumer<Throwable> onError) {
        RequestBody body = RequestBody.create(json, JSON_MEDIA_TYPE);
        post(url, body, headers, tag, onResponse, onError, json);
    }

    // ==================== POST 表单方法（回调方式）====================

    public void postForm(String url, Map<String, String> params, Consumer<HttpResponse> onResponse) {
        postForm(url, params, null, null, onResponse, null);
    }

    public void postForm(String url, Map<String, String> params, @Nullable Map<String, String> headers, Consumer<HttpResponse> onResponse) {
        postForm(url, params, headers, null, onResponse, null);
    }

    public void postForm(String url,
                         Map<String, String> params,
                         @Nullable Map<String, String> headers,
                         @Nullable Object tag,
                         Consumer<HttpResponse> onResponse,
                         @Nullable Consumer<Throwable> onError) {
        FormBody.Builder formBuilder = new FormBody.Builder(StandardCharsets.UTF_8);
        if (params != null) params.forEach(formBuilder::add);
        RequestBody body = formBuilder.build();
        post(url, body, headers, tag, onResponse, onError, paramsToString(params));
    }

    // ==================== 通用 POST 方法 ====================

    public void post(String url,
                     RequestBody body,
                     @Nullable Map<String, String> headers,
                     @Nullable Object tag,
                     Consumer<HttpResponse> onResponse,
                     @Nullable Consumer<Throwable> onError,
                     @Nullable String bodyForLog) {
        Request.Builder builder = new Request.Builder().url(url).post(body);
        if (headers != null) headers.forEach(builder::header);
        if (tag != null) builder.tag(tag);
        Request request = builder.build();
        logRequest(request, bodyForLog);
        executeAsync(request, onResponse, onError);
    }

    // ==================== 流式输出方法 ====================

    /**
     * 流式 POST JSON（SSE 或逐行 JSON）
     *
     * @param url          请求地址
     * @param json         请求体
     * @param headers      请求头（需包含 Accept: text/event-stream 或类似）
     * @param onChunk      每收到一块数据回调
     * @param onComplete   流结束回调
     * @param onError      错误回调
     */
    public void postJsonStream(String url,
                               String json,
                               @Nullable Map<String, String> headers,
                               Consumer<String> onChunk,
                               Runnable onComplete,
                               @Nullable Consumer<Throwable> onError) {
        RequestBody body = RequestBody.create(json, JSON_MEDIA_TYPE);
        Request.Builder builder = new Request.Builder().url(url).post(body);

        // 默认添加流式接受头
        builder.header("Accept", "text/event-stream");
        if (headers != null) headers.forEach(builder::header);

        Request request = builder.build();
        logRequest(request, json);
        executeStreamAsync(request, onChunk, onComplete, onError);
    }

    /**
     * 流式 GET
     */
    public void getStream(String url,
                          @Nullable Map<String, String> headers,
                          Consumer<String> onChunk,
                          Runnable onComplete,
                          @Nullable Consumer<Throwable> onError) {
        Request.Builder builder = new Request.Builder().url(url).get();
        builder.header("Accept", "text/event-stream");
        if (headers != null) headers.forEach(builder::header);

        Request request = builder.build();
        logRequest(request, null);
        executeStreamAsync(request, onChunk, onComplete, onError);
    }

    // ==================== 流式执行核心方法 ====================

    /**
     * 执行流式请求
     */
    // 更健壮的 SSE 解析器
    private void executeStreamAsync(Request request,
                                    Consumer<String> onChunk,
                                    Runnable onComplete,
                                    @Nullable Consumer<Throwable> onError) {

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                logError(request, e);
                if (onError != null) onError.accept(e);
            }

            @Override
            public void onResponse(Call call, Response response) {
                if (!response.isSuccessful()) {
                    if (onError != null) onError.accept(new IOException("HTTP " + response.code()));
                    return;
                }

                ResponseBody body = response.body();
                if (body == null) {
                    if (onError != null) onError.accept(new IOException("空响应体"));
                    return;
                }

                try (BufferedSource source = body.source()) {
                    StringBuilder dataBuffer = new StringBuilder();

                    while (!source.exhausted()) {
                        String line = source.readUtf8Line();
                        if (line == null) break;
                        System.out.println(line);
                        log.debug("SSE行: {}", line);

                        if (line.startsWith("data: ")) {
                            // 新数据行，先发送之前累积的
                            if (dataBuffer.length() > 0) {
                                String data = dataBuffer.toString();
                                if (!"[DONE]".equals(data)) {
                                    onChunk.accept(data);
                                }
                                dataBuffer.setLength(0);
                            }

                            // 开始新数据
                            dataBuffer.append(line.substring(6));

                        } else if (line.isEmpty()) {
                            // 空行表示数据结束
                            if (dataBuffer.length() > 0) {
                                String data = dataBuffer.toString();
                                dataBuffer.setLength(0);

//                                if ("[DONE]".equals(data)) {
//                                    log.info("收到 [DONE]");
//                                    break;
//                                }

                                log.debug("发送数据: {}", truncateString(data, 100));
                                onChunk.accept(data);
                            }

                        } else {
                            // 数据继续（以空格开头表示续行）
                            dataBuffer.append(line);
                        }
                    }

                    // 处理最后剩余
                    if (dataBuffer.length() > 0) {
                        String data = dataBuffer.toString();
                        if (!"[DONE]".equals(data)) {
                            onChunk.accept(data);
                        }
                    }

                    onComplete.run();

                } catch (Exception e) {
                    log.error("流式读取失败", e);
                    if (onError != null) onError.accept(e);
                }
            }
        });
    }
    // ==================== 日志打印方法 ====================

    private void logRequest(Request request, @Nullable String bodyString) {
        String method = request.method();
        String url = request.url().toString();

        log.info("┌─────────────────────────────────────────");
        log.info("│ 🚀 HTTP REQUEST");
        log.info("├─────────────────────────────────────────");
        log.info("│ 方法: {}", method);
        log.info("│ URL:  {}", url);

        Headers headers = request.headers();
        if (headers.size() > 0) {
            log.info("│ 请求头:");
            for (int i = 0; i < headers.size(); i++) {
                String name = headers.name(i);
                String value = headers.value(i);
                if (isSensitiveHeader(name)) {
                    value = value.substring(0, Math.min(10, value.length())) + "***";
                }
                log.info("│   {}: {}", name, value);
            }
        }

        if (bodyString != null && !bodyString.isEmpty()) {
            log.info("│ 请求体:");
            log.info("│   {}", truncateString(bodyString, 1000));
        }

        log.info("└─────────────────────────────────────────");
    }

    private void logResponse(Response response, HttpResponse httpResponse, @Nullable String errorMsg) {
        String url = response.request().url().toString();

        log.info("┌─────────────────────────────────────────");
        log.info("│ 📥 HTTP RESPONSE");
        log.info("├─────────────────────────────────────────");
        log.info("│ URL:    {}", url);
        log.info("│ 状态码: {}", response.code());
        log.info("│ 消息:   {}", response.message());
        log.info("│ 成功:   {}", response.isSuccessful());

        Headers headers = response.headers();
        if (headers.size() > 0) {
            log.info("│ 响应头:");
            for (int i = 0; i < Math.min(headers.size(), 10); i++) {
                log.info("│   {}: {}", headers.name(i), headers.value(i));
            }
        }

        if (errorMsg != null) {
            log.error("│ ❌ 错误: {}", errorMsg);
        } else if (httpResponse != null && httpResponse.getBody() != null) {
            log.info("│ 响应体:");
            log.info("│   {}", truncateString(httpResponse.getBody(), 1000));
        }

        log.info("└─────────────────────────────────────────");
    }

    private void logError(Request request, Throwable error) {
        log.error("┌─────────────────────────────────────────");
        log.error("│ ❌ HTTP ERROR");
        log.error("├─────────────────────────────────────────");
        log.error("│ 方法:   {}", request.method());
        log.error("│ URL:    {}", request.url());
        log.error("│ 异常:   {}", error.getClass().getSimpleName());
        log.error("│ 消息:   {}", error.getMessage());
        if (log.isDebugEnabled()) {
            log.error("│ 堆栈:", error);
        }
        log.error("└─────────────────────────────────────────");
    }

    private boolean isSensitiveHeader(String name) {
        String lower = name.toLowerCase();
        return lower.contains("authorization") || lower.contains("token") || lower.contains("cookie");
    }

    private String truncateString(String str, int maxLength) {
        if (str == null) return "null";
        if (str.length() <= maxLength) return str;
        return str.substring(0, maxLength) + "... (共" + str.length() + "字符)";
    }

    private String paramsToString(Map<String, String> params) {
        if (params == null || params.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        params.forEach((k, v) -> {
            if (sb.length() > 0) sb.append("&");
            sb.append(k).append("=").append(v);
        });
        return sb.toString();
    }

    // ==================== CompletableFuture 方式 ====================

    public CompletableFuture<HttpResponse> getAsync(String url) {
        return getAsync(url, null, null);
    }

    public CompletableFuture<HttpResponse> getAsync(String url, @Nullable Map<String, String> headers) {
        return getAsync(url, headers, null);
    }

    public CompletableFuture<HttpResponse> getAsync(String url,
                                                    @Nullable Map<String, String> headers,
                                                    @Nullable Object tag) {
        CompletableFuture<HttpResponse> future = new CompletableFuture<>();
        get(url, headers, tag, future::complete, future::completeExceptionally);
        return future;
    }

    public CompletableFuture<HttpResponse> postJsonAsync(String url, String json) {
        return postJsonAsync(url, json, null, null);
    }

    public CompletableFuture<HttpResponse> postJsonAsync(String url, String json, @Nullable Map<String, String> headers) {
        return postJsonAsync(url, json, headers, null);
    }

    public CompletableFuture<HttpResponse> postJsonAsync(String url,
                                                         String json,
                                                         @Nullable Map<String, String> headers,
                                                         @Nullable Object tag) {
        CompletableFuture<HttpResponse> future = new CompletableFuture<>();
        postJson(url, json, headers, tag, future::complete, future::completeExceptionally);
        return future;
    }

    public CompletableFuture<HttpResponse> postFormAsync(String url, Map<String, String> params) {
        return postFormAsync(url, params, null, null);
    }

    public CompletableFuture<HttpResponse> postFormAsync(String url, Map<String, String> params, @Nullable Map<String, String> headers) {
        return postFormAsync(url, params, headers, null);
    }

    public CompletableFuture<HttpResponse> postFormAsync(String url,
                                                         Map<String, String> params,
                                                         @Nullable Map<String, String> headers,
                                                         @Nullable Object tag) {
        CompletableFuture<HttpResponse> future = new CompletableFuture<>();
        postForm(url, params, headers, tag, future::complete, future::completeExceptionally);
        return future;
    }

    // ==================== 普通执行核心方法 ====================

    private void executeAsync(Request request,
                              Consumer<HttpResponse> onResponse,
                              @Nullable Consumer<Throwable> onError) {
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                logError(request, e);
                if (onError != null) onError.accept(e);
            }

            @Override
            public void onResponse(Call call, Response response) {
                HttpResponse result = new HttpResponse();
                result.setCode(response.code());
                result.setMessage(response.message());
                result.setHeaders(response.headers().toMultimap());
                result.setSuccessful(response.isSuccessful());

                String errorMsg = null;

                try (ResponseBody body = response.body()) {
                    if (body != null) {
                        byte[] bytes = body.bytes();
                        result.setBytes(bytes);
                        result.setBody(new String(bytes, StandardCharsets.UTF_8));
                    }
                } catch (IOException e) {
                    errorMsg = "读取响应体失败: " + e.getMessage();
                    log.error("读取响应体失败", e);
                }

                logResponse(response, result, errorMsg);

                if (errorMsg != null && onError != null) {
                    onError.accept(new IOException(errorMsg));
                    return;
                }

                onResponse.accept(result);
            }
        });
    }

    // ==================== 取消操作 ====================

    public void cancelByTag(Object tag) {
        for (Call call : client.dispatcher().queuedCalls()) {
            if (tag.equals(call.request().tag())) {
                call.cancel();
                log.info("已取消排队中的请求: {}", tag);
            }
        }
        for (Call call : client.dispatcher().runningCalls()) {
            if (tag.equals(call.request().tag())) {
                call.cancel();
                log.info("已取消运行中的请求: {}", tag);
            }
        }
    }

    public void cancelAll() {
        client.dispatcher().cancelAll();
        log.info("已取消所有请求");
    }

    // ==================== 资源清理 ====================

    @Override
    public void destroy() {
        log.info("正在关闭 HTTP 客户端...");
        cancelAll();
        client.dispatcher().executorService().shutdown();
        client.connectionPool().evictAll();
    }

    // ==================== 响应对象 ====================

    @lombok.Data
    public static class HttpResponse {
        private int code;
        private String message;
        private String body;
        private byte[] bytes;
        private Map<String, java.util.List<String>> headers;
        private boolean successful;

        public boolean isOk() {
            return code >= 200 && code < 300;
        }
    }
}