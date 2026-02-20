package org.sk.sksite.handle;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.sk.sksite.Api;
import org.sk.sksite.bean.DuckPhotoBean;
import org.sk.sksite.bean.SqlPrivateMessageBean;
import org.sk.sksite.sql.PrivateMessageDAO;
import org.sk.sksite.util.AsyncHttpUtil;
import org.sk.sksite.util.HttpUtil;

import java.util.function.Consumer;

public class PrivateCommandHandle {
    public interface PrivateCommandHandleInterface {
        void success(long user_id);
        void fail(long user_id);
    }
        public static void handlePrivateCommand(String command,long user_id,PrivateCommandHandleInterface privateCommandHandleInterface){
            if(command.equals(".删除历史记忆")){
                if ( new PrivateMessageDAO().deleteByBelong(user_id)){
                    privateCommandHandleInterface.success(user_id);
                    MessageHandle.sendPrivateMessage(user_id,"删除成功");
                }else{
                    privateCommandHandleInterface.fail(user_id);
                    MessageHandle.sendPrivateMessage(user_id,"删除失败");
                }

            } else if (command.equals("看看福")) {
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("r18Type", 1);
                new AsyncHttpUtil().postJson(Api.get_adult_photo(), new Gson().toJson(jsonObject), new Consumer<AsyncHttpUtil.HttpResponse>() {
                    @Override
                    public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                        System.out.println(httpResponse.getBody());
                        DuckPhotoBean duckPhotoBean = new Gson().fromJson(httpResponse.getBody(), DuckPhotoBean.class);
                        if (duckPhotoBean.errCode.equals("200")) {
                            MessageHandle.sendPrivateImage(user_id, duckPhotoBean.data.get(0).urlsList.get(0).url);

                        } else {
                            MessageHandle.sendPrivateMessage(user_id, "图床出错了喵");
                        }
                    }
                });
            }else if (command.equals(".功能")) {
                MessageHandle.sendPrivateMessage(user_id,"看看福：看看群友的福图,私聊可以和ai聊天\n引用图片后发送“识图”进行图像识别\n(后续功能开发中)");
            }else{
                PrivateMessageDAO privateMessageDAO = new PrivateMessageDAO();
                privateMessageDAO.insertPrivateMessage(new SqlPrivateMessageBean(user_id,
                        user_id,
                        command));
                HttpUtil.sendAiMessagePrivate(command,user_id);
            }
        }
}
