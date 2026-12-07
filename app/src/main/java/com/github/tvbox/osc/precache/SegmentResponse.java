package com.github.tvbox.osc.precache;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;

/**
 * 分片代理的结果，不依赖 NanoHTTPD。字段语义见 add-hls-precache-core 的 design.md「跨 change 接口」。
 */
public final class SegmentResponse implements Closeable {
    /** length 取这个值，表示长度未知。 */
    public static final long UNKNOWN_LENGTH = -1L;

    /** 这次响应从哪来，只用于日志和统计，不影响响应内容。 */
    public enum Source {
        /** 分片已完整下载到磁盘，直接读文件。 */
        HIT,
        /** 分片正在预缓存（或被别的请求下载），跟读这次下载。 */
        JOIN,
        /** 没有缓存也没有进行中的下载，现在才开始按需下载。 */
        MISS,
        /** 会话已降级，纯转发源站。 */
        FORWARD,
        /** 没有经过会话（参数错误、会话已失效、内部错误等）。 */
        NONE
    }

    /** HTTP 状态码。成功时固定为 200。 */
    public final int status;
    /** 只在 status == 200 时不为 null。 */
    public final InputStream body;
    /** body 的字节数；未知时为 UNKNOWN_LENGTH；错误响应时为 0。 */
    public final long length;
    /** 一定不为 null；错误响应时为 "text/plain"。 */
    public final String contentType;
    /** 一定不为 null。 */
    public final Source source;

    SegmentResponse(int status, InputStream body, long length, String contentType) {
        this(status, body, length, contentType, Source.NONE);
    }

    private SegmentResponse(int status, InputStream body, long length, String contentType, Source source) {
        this.status = status;
        this.body = body;
        this.length = length;
        this.contentType = contentType;
        this.source = source;
    }

    /** 同样的响应，标上来源；已经标过的保持不变。body 不复制，只是转交。 */
    SegmentResponse from(Source source) {
        if (this.source != Source.NONE) return this;
        return new SegmentResponse(status, body, length, contentType, source);
    }

    static SegmentResponse error(int status) {
        return new SegmentResponse(status, null, 0, "text/plain");
    }

    /** 关闭 body。可以重复调用，不抛异常。 */
    @Override
    public void close() {
        if (body == null) return;
        try {
            body.close();
        } catch (IOException ignored) {
        }
    }
}
