package org.sk.sksite.handle;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.sk.sksite.Api;
import org.sk.sksite.bean.DuckPhotoBean;
import org.sk.sksite.sql.RegisterDAO;
import org.sk.sksite.util.AsyncHttpUtil;
import org.sk.sksite.util.HttpUtil;

import java.util.Map;
import java.util.function.Consumer;

public class CommandHandle {
    public interface CommandHandlerCallback{
        void onSuccess(String text);
        void onFailure(String text);
    }
    public static void handleCommand(String command,long group_id,long user_id,CommandHandlerCallback callback){
        if(command.equals(".电子泔水注册")){
            RegisterDAO registerDAO=new RegisterDAO();
            if (registerDAO.insertGroupMessage(group_id)){
                callback.onSuccess("注册成功");
            }
            else{
                callback.onFailure("该群已注册");
            }
        }
        else if(command.equals(".电子泔水注销")){
            RegisterDAO registerDAO=new RegisterDAO();
            if (registerDAO.deleteGroupMessage(group_id)){
                callback.onSuccess("注销成功");
            }
            else{
                callback.onFailure("该群未注册");
            }
        } else if (command.equals("看看妞")) {
            Map<String,String> params=Map.of("content-type","application/json");
            new AsyncHttpUtil().get(Api.get_anime_photo(),params, new Consumer<AsyncHttpUtil.HttpResponse>() {
                @Override
                public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                    // 正确方式
                    String responseString = httpResponse.getBody(); // 先读字符串
                    imageUrlClass imageUrlClass=new Gson().fromJson(responseString,imageUrlClass.class);
                    if(imageUrlClass.code==200){
                        MessageHandle.sendGroupImageMessage(group_id,imageUrlClass.url);
                    }else{
                        MessageHandle.sendGroupMessage(group_id,"图床出错了喵");
                    }
                }
            });
        } else if (command.equals("看看腿")) {
            new AsyncHttpUtil().get(Api.get_leg_photo(), new Consumer<AsyncHttpUtil.HttpResponse>() {
                @Override
                public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                    // 正确方式
                    String responseString = httpResponse.getBody(); // 先读字符串
                    imageUrlClass imageUrlClass=new Gson().fromJson(responseString,imageUrlClass.class);
                    MessageHandle.sendGroupImageMessage(group_id,imageUrlClass.img);

                }
            });
        } else if (command.equals("看看福")) {
            JsonObject jsonObject=new JsonObject();
            jsonObject.addProperty("r18Type",1);
            new AsyncHttpUtil().postJson(Api.get_adult_photo(), new Gson().toJson(jsonObject), new Consumer<AsyncHttpUtil.HttpResponse>() {
                @Override
                public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                    System.out.println(httpResponse.getBody());
                    DuckPhotoBean duckPhotoBean=new Gson().fromJson(httpResponse.getBody(),DuckPhotoBean.class);
                    if(duckPhotoBean.errCode.equals("200")){
                        MessageHandle.sendPrivateImage(user_id,duckPhotoBean.data.get(0).urlsList.get(0).url);
                        MessageHandle.sendGroupMessage(group_id,"已发送,去看看私聊吧(没加好友可能会看不到)");
                    }else{
                        MessageHandle.sendGroupMessage(group_id,"图床出错了喵");
                    }
                }
            });

        } else if (command.equals(".功能")) {
            MessageHandle.sendGroupMessage(group_id,"看看妞：看看二次元图片\n看看腿：看看群友的腿图\n看看福：看看群友的福图\n.电子泔水注册：注册电子泔水功能\n.电子泔水注销：注销电子泔水功能\n引用图片后发送“识图”进行图像识别");
        }
    }
    public static class imageUrlClass{
        public static int code=200;
        public String url;
        public String img;
    }
}
