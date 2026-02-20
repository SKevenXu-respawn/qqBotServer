package org.sk.sksite.handle;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import org.sk.sksite.Api;
import org.sk.sksite.bean.LLBotSendBean;
import org.sk.sksite.bean.Message;
import org.sk.sksite.util.AsyncHttpUtil;
import org.sk.sksite.util.HttpUtil;

import java.util.Arrays;
import java.util.function.Consumer;

public class MessageHandle {
    private static final Gson gson=new GsonBuilder().setPrettyPrinting().create();
    public static void sendGroupImageMessage(long group_id,String image_url){
        String json=gson.toJson(new LLBotSendBean.send_group_message(group_id, Arrays.asList(new Message("image", new Message.Image(image_url)))));
        new AsyncHttpUtil().postJson(Api.llbot_send_group_message(), json, new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                System.out.println(new String(httpResponse.getBody()));
            }
        });
    }
    public static void sendGroupMessage(long group_id,String content){
        String json=gson.toJson(new LLBotSendBean.send_group_message(group_id, Arrays.asList(new Message("text", new Message.Text(content)))));
        new AsyncHttpUtil().postJson(Api.llbot_send_group_message(), json, new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                System.out.println(new String(httpResponse.getBody()));
            }
        });
    }
    public static void forwardSingleMessageGroup(long message_id,long group_id){
        JsonObject jsonObject=new JsonObject();
        jsonObject.addProperty("message_id",message_id);
        jsonObject.addProperty("group_id",group_id);
        new AsyncHttpUtil().postJson(Api.llbot_forward_single_message_group(), new Gson().toJson(jsonObject), new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                System.out.println(new String(httpResponse.getBody()));
            }
        });
    }

    public static void sendPrivateMessage(long userId, String text) {
        String json=gson.toJson(new LLBotSendBean.send_private_message(userId, Arrays.asList(new Message("text", new Message.Text(text)))));
        new AsyncHttpUtil().postJson(Api.llbot_send_private_message(), json, new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                System.out.println(new String(httpResponse.getBody()));
            }
        });
    }
    public static void sendPrivateImage(long userId, String image_url) {
        String json=gson.toJson(new LLBotSendBean.send_private_message(userId, Arrays.asList(new Message("image", new Message.Image(image_url)))));
        new AsyncHttpUtil().postJson(Api.llbot_send_private_message(), json, new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                System.out.println(new String(httpResponse.getBody()));
            }
        });
    }
}
