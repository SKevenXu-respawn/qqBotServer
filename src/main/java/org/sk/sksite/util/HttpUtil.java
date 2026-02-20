package org.sk.sksite.util;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.sk.sksite.Api;
import org.sk.sksite.bean.*;
import org.sk.sksite.builder.MilkyMessageBuilder;
import org.sk.sksite.handle.MessageHandle;
import org.sk.sksite.sql.GroupMessageDAO;
import org.sk.sksite.sql.PrivateMessageDAO;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class HttpUtil {
    private static final GroupMessageDAO groupMessageDAO = new GroupMessageDAO();
    /**
     * 发送群聊消息（线程安全）
     */
    public static void sendMessage(String message) {
        if (message.trim().length() == 0){
            return;
        }

        String builder=  new MilkyMessageBuilder()
                .group(1009623489)
                .text(message)
                .buildGroupMessageJson();

        new AsyncHttpUtil().postJson(Api.llbot_send_group_message(),builder, new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                System.out.println(new Gson().toJson(httpResponse));
            }
        });
    }
    /**
     * 发送群聊消息（线程安全）
     */
    public static void sendImage(String image_url) {
        if (image_url.trim().length() == 0){
            return;
        }

        String builder=  new MilkyMessageBuilder()
                .group(1009623489)
                .image(image_url)
                .buildGroupMessageJson();

        new AsyncHttpUtil().postJson(Api.send_group_message(),builder, new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                System.out.println(new Gson().toJson(httpResponse));
            }
        });
    }
    public static void sendForwardedMessage(MessageBean.OutgoingForwardedMessage message) {

        new AsyncHttpUtil().postJson(Api.send_group_message(),new Gson().toJson(message), new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                System.out.println(new Gson().toJson(httpResponse));
            }
        });
    }
    public static void getForwardedMessages(String forward_id){
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("forward_id",forward_id);
        new AsyncHttpUtil().postJson(Api.get_forwarded_messages(),new Gson().toJson(jsonObject), new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                sendMessage(new Gson().toJson(httpResponse));
            }
        });
    }
    public static void sendAiMessage(String content,long group_id,long user_id){
        StringBuilder sb=new StringBuilder();
        Map<String,String> headers = Map.of("Authorization", "Bearer " + Api.API_AI_KEY,
                "Content-Type", "application/json");
        List<AiChatBean.messages> messages =new ArrayList<>();
        messages.add(new AiChatBean.messages("system",Api.AI_PROMOT));
        messages.add(new AiChatBean.messages("user",content));
        GroupMessageDAO groupMessageDAO = new GroupMessageDAO();
        StringBuilder contextSb=new StringBuilder();
        List<SqlGroupMessageBean> groupMessages = groupMessageDAO.findMessagesByGroup(group_id);
        groupMessages.forEach(groupMessage -> {
            if (groupMessage.user_id==00001){
                messages.add(new AiChatBean.messages("assistant",groupMessage.text));
            }else{
                messages.add(new AiChatBean.messages("user",groupMessage.text));
            }
        });
        AiChatBean aiChatBean = new AiChatBean(Api.MODEL,
                true,
                messages,
                false,false);
        new AsyncHttpUtil().postJsonStream(Api.API_AI_HOST, new Gson().toJson(aiChatBean), headers, new Consumer<String>() {
            @Override
            public void accept(String s) {
                // 解析 SSE 数据
                String json = s.replace("data:", "").trim();
                if (json.isEmpty() || "[DONE]".equals(json)) return;

                AiResponseBeanStream aiResponse = new Gson().fromJson(json, AiResponseBeanStream.class);
                if (aiResponse == null || aiResponse.choices == null) return;

                for (AiResponseBeanStream.Choices choice : aiResponse.choices) {
                    if (choice.delta == null || choice.delta.content == null) continue;

                    String content = choice.delta.content;

                    // 逐个字符处理，遇到标点立即发送
                    for (char c : content.toCharArray()) {
                        sb.append(c);

                        // 检查是否是句子结束标点
                        if (c == '。' || c == '？' || c == '！' || c == '?' || c == '!') {
                            // 立即发送完整句子
                            //sendMessage(sb.toString());
                            MessageHandle.sendGroupMessage(group_id,sb.toString());
                            groupMessageDAO.insertGroupMessage(new SqlGroupMessageBean(
                                    group_id,
                                    00001,
                                    null,
                                    sb.toString(),
                                    System.currentTimeMillis()));
                            sb.setLength(0);  // 清空，准备下一句
                        }
                    }
                }
            }
        }, new Runnable() {
            @Override
            public void run() {
                if (sb.length() > 0) {
                    MessageHandle.sendGroupMessage(group_id,sb.toString());
                    //sendMessage(sb.toString());
                    groupMessageDAO.insertGroupMessage(new SqlGroupMessageBean(
                            group_id,
                            00001,
                            null,
                            sb.toString(),
                            System.currentTimeMillis()));
                    sb.setLength(0);
                }
            }
        }, new Consumer<Throwable>() {
            @Override
            public void accept(Throwable throwable) {

            }
        });
    }
    public static void sendAiMessagePrivate(String content,long user_id){
        StringBuilder sb=new StringBuilder();
        Map<String,String> headers = Map.of("Authorization", "Bearer " + Api.API_AI_KEY,
                "Content-Type", "application/json");
        List<AiChatBean.messages> messages =new ArrayList<>();
        messages.add(new AiChatBean.messages("system",Api.AI_PROMOT_PRIVATE));
        messages.add(new AiChatBean.messages("user",content));
        PrivateMessageDAO privateMessageDAO = new PrivateMessageDAO();
        List<SqlPrivateMessageBean> privateMessages = privateMessageDAO.findMessagesByBelong(user_id);

        AiChatBean.messages lastMessage = null;

        for (SqlPrivateMessageBean privateMessage : privateMessages) {
            String role = privateMessage.getUser_id() == 1 ? "assistant" : "user";
            String text = privateMessage.getText();

            // 如果上一个消息存在且角色相同，则合并内容
            if (lastMessage != null && lastMessage.getRole().equals(role)) {
                lastMessage.setContent(lastMessage.getContent() + "\n" + text);
            } else {
                // 角色不同或首次，创建新消息
                lastMessage = new AiChatBean.messages(role, text);
                messages.add(lastMessage);
            }
        }
        AiChatBean aiChatBean = new AiChatBean(Api.MODEL,
                true,
                messages,false,false);
        new AsyncHttpUtil().postJsonStream(Api.API_AI_HOST, new Gson().toJson(aiChatBean), headers, new Consumer<String>() {
            @Override
            public void accept(String s) {
                // 解析 SSE 数据
                String json = s.replace("data:", "").trim().replaceAll( "\n","");
                if (json.isEmpty() || "[DONE]".equals(json)) return;

                AiResponseBeanStream aiResponse = new Gson().fromJson(json, AiResponseBeanStream.class);
                if (aiResponse == null || aiResponse.choices == null) return;

                for (AiResponseBeanStream.Choices choice : aiResponse.choices) {
                    if (choice.delta == null || choice.delta.content == null) continue;

                    String content = choice.delta.content.trim().replaceAll( "\n","");

                    // 逐个字符处理，遇到标点立即发送
                    for (char c : content.toCharArray()) {
                        sb.append(c);

                        // 检查是否是句子结束标点
                        if (c == '。' || c == '？') {
                            // 立即发送完整句子
                            MessageHandle.sendPrivateMessage(user_id,sb.toString());
                            privateMessageDAO.insertPrivateMessage(new SqlPrivateMessageBean(
                                    00001,
                                    user_id,
                                    sb.toString()));
                            sb.setLength(0);  // 清空，准备下一句
                        }
                    }
                }
            }
        }, new Runnable() {
            @Override
            public void run() {
                if (sb.length() > 0) {
                    MessageHandle.sendPrivateMessage(user_id,sb.toString());
                    //sendMessage(sb.toString());
                    privateMessageDAO.insertPrivateMessage(new SqlPrivateMessageBean(
                            00001,
                            user_id,
                            sb.toString()));
                    sb.setLength(0);
                }
            }
        }, new Consumer<Throwable>() {
            @Override
            public void accept(Throwable throwable) {

            }
        });
    }
    public static void sendPhotoSearchMessageGroup(long group_id, List<Message> messages){
        LLBotSendBean.send_group_message send_group_message = new LLBotSendBean.send_group_message(group_id, messages);
        new AsyncHttpUtil().postJson(Api.llbot_send_group_message(), new Gson().toJson(send_group_message), new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {

            }
        });
    }
    public static void sendPhotoSearchMessagePrivate(long user_id, List<Message> messages){
        LLBotSendBean.send_private_message send_private_message = new LLBotSendBean.send_private_message(user_id, messages);
        new AsyncHttpUtil().postJson(Api.llbot_send_private_message(), new Gson().toJson(send_private_message), new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {

            }
        });
    }
    public static void searchPhoto(String url,long group_id,long user_id,long messageId){
        List<Message> messages = new ArrayList<>();
        Map<String,String> headers = new HashMap<>();
        headers.put("Referer", "https://saucenao.com/search.php");
        String decodeUrl=URLEncoder.encode(url, StandardCharsets.UTF_8);
        new AsyncHttpUtil().getWithProxy(Api.photo_search(decodeUrl, 999, 2, 3), "127.0.0.1", 7897, new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                photoBean photoBean = new Gson().fromJson(httpResponse.getBody(), photoBean.class);
                if (photoBean.header.status == 0) {
                    if (group_id != 0) {
                        messages.add(new Message("reply", new Message.Reply(messageId)));
                        for (photoBean.Results results : photoBean.results) {
                            try {
                                messages.add(new Message("image", new Message.Image(new AsyncHttpUtil().downloadThumbnailAsBase64Sync(results.header.thumbnail, "127.0.0.1", 7897))));
                                messages.add(new Message("text", new Message.Text("标题: "+results.data.title+"\n相似度: "+results.header.similarity+"\n链接: "+(results.data.ext_urls.size()>0? results.data.ext_urls.get(0):results.header.thumbnail))));
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        }
                        sendPhotoSearchMessageGroup(group_id, messages);
                    }
                    if (user_id != 0) {
                        messages.add(new Message("reply", new Message.Reply(messageId)));
                        for (photoBean.Results results : photoBean.results) {
                            try {
                                messages.add(new Message("image", new Message.Image(new AsyncHttpUtil().downloadThumbnailAsBase64Sync(results.header.thumbnail, "127.0.0.1", 7897))));
                                messages.add(new Message("text", new Message.Text("标题: "+results.data.title+"\n相似度: "+results.header.similarity+"\n链接: "+(results.data.ext_urls.size()>0? results.data.ext_urls.get(0):results.header.thumbnail))));
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        }
                        sendPhotoSearchMessagePrivate(user_id, messages);
                    }
                } else {
                    if (group_id != 0){
                        MessageHandle.sendGroupMessage(group_id, "报错了喵"+httpResponse.getBody());
                    }
                    if (user_id != 0){
                        MessageHandle.sendPrivateMessage(user_id, "报错了喵"+httpResponse.getBody());
                    }
                }
            }
        }, new Consumer<Throwable>() {
            @Override
            public void accept(Throwable throwable) {
                System.out.println(throwable);
                if (group_id != 0){
                    MessageHandle.sendGroupMessage(group_id, "报错了喵"+throwable.getMessage());
                }
                if (user_id != 0){
                    MessageHandle.sendPrivateMessage(user_id, "报错了喵"+throwable.getMessage());
                }
            }
        });
    }
    public static void getMessageDetail(long message_id,
                                        Consumer<LLBotMessageDetailBean> onSuccess) {

        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("message_id", message_id);

        new AsyncHttpUtil().postJson(Api.llbot_get_msg_detail(),
                new Gson().toJson(jsonObject),
                new Consumer<AsyncHttpUtil.HttpResponse>() {
                    @Override
                    public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                        try {
                            LLBotMessageDetailBean bean = new Gson().fromJson(
                                    httpResponse.getBody(),
                                    LLBotMessageDetailBean.class
                            );
                            onSuccess.accept(bean);
                        } catch (Exception e) {
                        }
                    }
                });
    }

}
