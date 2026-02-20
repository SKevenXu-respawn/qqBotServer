package org.sk.sksite.builder;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import lombok.Builder;
import lombok.Data;
import org.sk.sksite.bean.MessageBean;

import java.util.ArrayList;
import java.util.List;

/**
 * Milky 协议消息段构造器（Gson 版本）
 */
public class MilkyMessageBuilder {

    private final List<OutgoingSegment> segments = new ArrayList<>();
    private long peerId;      // 新增：群号/私聊对象ID
    private final Gson gson = new GsonBuilder()
            .serializeNulls()           // 保留 null 字段
            .disableHtmlEscaping()      // 不转义 HTML 字符
            .create();

    // ==================== 消息段构造方法 ====================
    // ==================== 消息目标设置 ====================

    /**
     * 设置为群消息
     */
    public MilkyMessageBuilder group(long groupId) {
        this.peerId = groupId;
        return this;
    }

    /**
     * 设置为私聊消息
     */
    public MilkyMessageBuilder privateChat(long userId) {
        this.peerId = userId;
        return this;
    }
    /**
     * 构建为完整的群消息请求体 JSON
     */
    public String buildGroupMessageJson() {
        GroupMessageRequest request = new GroupMessageRequest(
                peerId,
                new ArrayList<>(segments)
        );
        return gson.toJson(request);
    }

    // ... existing build methods ...

    // ==================== 请求体数据类 ====================

    @Data
    private static class GroupMessageRequest {


        @SerializedName("group_id")
        private final long group_id;

        private final List<OutgoingSegment> message;

        public GroupMessageRequest( long group_id, List<OutgoingSegment> message) {
            this.group_id = group_id;
            this.message = message;
        }
    }
    /**
     * 添加文本
     */
    public MilkyMessageBuilder text(String content) {
        segments.add(OutgoingSegment.builder()
                .type("text")
                .data(new TextData(content))
                .build());
        return this;
    }

    /**
     * @某人
     */
    public MilkyMessageBuilder mention(long userId) {
        segments.add(OutgoingSegment.builder()
                .type("mention")
                .data(new MentionData(userId))
                .build());
        return this;
    }

    /**
     * @全体成员
     */
    public MilkyMessageBuilder mentionAll() {
        segments.add(OutgoingSegment.builder()
                .type("mention_all")
                .data(new EmptyData())
                .build());
        return this;
    }

    /**
     * 添加表情
     */
    public MilkyMessageBuilder face(String faceId) {
        return face(faceId, false);
    }

    public MilkyMessageBuilder face(String faceId, boolean isLarge) {
        segments.add(OutgoingSegment.builder()
                .type("face")
                .data(new FaceData(faceId, isLarge))
                .build());
        return this;
    }

    /**
     * 回复某条消息
     */
    public MilkyMessageBuilder reply(long messageSeq) {
        segments.add(OutgoingSegment.builder()
                .type("reply")
                .data(new ReplyData(messageSeq))
                .build());
        return this;
    }

    /**
     * 添加图片
     */
    public MilkyMessageBuilder image(String uri) {
        return image(uri, "normal", null);
    }

    public MilkyMessageBuilder image(String uri, String subType) {
        return image(uri, subType, null);
    }

    public MilkyMessageBuilder image(String uri, String subType, String summary) {
        segments.add(OutgoingSegment.builder()
                .type("image")
                .data(new ImageData(uri, subType, summary))
                .build());
        return this;
    }

    /**
     * 添加语音
     */
    public MilkyMessageBuilder record(String uri) {
        segments.add(OutgoingSegment.builder()
                .type("record")
                .data(new RecordData(uri))
                .build());
        return this;
    }

    /**
     * 添加视频
     */
    public MilkyMessageBuilder video(String uri) {
        return video(uri, null);
    }

    public MilkyMessageBuilder video(String uri, String thumbUri) {
        segments.add(OutgoingSegment.builder()
                .type("video")
                .data(new VideoData(uri, thumbUri))
                .build());
        return this;
    }

    // ==================== 构建输出 ====================

    /**
     * 构建为 JSON 字符串
     */
    public String buildJson() {
        return gson.toJson(segments);
    }

    /**
     * 构建为对象列表
     */
    public List<OutgoingSegment> build() {
        return new ArrayList<>(segments);
    }

    /**
     * 获取 Gson 实例（用于其他序列化）
     */
    public Gson getGson() {
        return gson;
    }

    // ==================== 数据类定义（Gson 注解） ====================

    @Data
    @Builder
    public static class OutgoingSegment {
        private String type;
        private Object data;

        public OutgoingSegment(String type, Object data) {
            this.type = type;
            this.data = data;
        }
    }


    // --- 各种 Data 类型 ---

    @Data
    public static class TextData {
        private final String text;

        public TextData(String text) {
            this.text = text;
        }
    }

    @Data
    public static class MentionData {
        @SerializedName("user_id")
        private final long userId;

        public MentionData(long userId) {
            this.userId = userId;
        }
    }

    @Data
    public static class EmptyData {}

    @Data
    public static class FaceData {
        @SerializedName("face_id")
        private final String faceId;

        @SerializedName("is_large")
        private final boolean isLarge;

        public FaceData(String faceId, boolean isLarge) {
            this.faceId = faceId;
            this.isLarge = isLarge;
        }
    }

    @Data
    public static class ReplyData {
        @SerializedName("message_seq")
        private final long messageSeq;

        public ReplyData(long messageSeq) {
            this.messageSeq = messageSeq;
        }
    }

    @Data
    public static class ImageData {
        private final String uri;

        @SerializedName("sub_type")
        private final String subType;

        private final String summary;

        public ImageData(String uri, String subType, String summary) {
            this.uri = uri;
            this.subType = subType;
            this.summary = summary;
        }
    }

    @Data
    public static class RecordData {
        private final String uri;

        public RecordData(String uri) {
            this.uri = uri;
        }
    }

    @Data
    public static class VideoData {
        private final String uri;

        @SerializedName("thumb_uri")
        private final String thumbUri;

        public VideoData(String uri, String thumbUri) {
            this.uri = uri;
            this.thumbUri = thumbUri;
        }
    }

    public static class ForwardData {
        private final long user_id;
        private final String sender_name;
        List<MessageBean.DataX.Segments> segments;

        public ForwardData(long user_id, String sender_name, List<MessageBean.DataX.Segments> segments) {
            this.user_id = user_id;
            this.sender_name = sender_name;
            this.segments = segments;
        }
    }
}