package org.sk.sksite.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import lombok.extern.slf4j.Slf4j;
import org.sk.sksite.Api;
import org.sk.sksite.bean.LLBotMessageBean;
import org.sk.sksite.bean.LLBotMessageDetailBean;
import org.sk.sksite.bean.SqlGroupMessageBean;
import org.sk.sksite.bean.SqlPrivateMessageBean;
import org.sk.sksite.handle.CommandHandle;
import org.sk.sksite.handle.MessageHandle;
import org.sk.sksite.handle.PrivateCommandHandle;
import org.sk.sksite.sql.GroupMessageDAO;
import org.sk.sksite.sql.PrivateMessageDAO;
import org.sk.sksite.sql.RegisterDAO;
import org.sk.sksite.util.AsyncHttpUtil;
import org.sk.sksite.util.HttpUtil;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 消息接收控制器 - 根路径监听
 */
@Slf4j
@RestController
@RequestMapping("/")  // 根路径
public class MessageController {

    private Gson gson=new GsonBuilder().setPrettyPrinting().create();


    /**
     * 根路径接收所有 POST 请求
     */
    @PostMapping
    public Map<String, Object> receiveRoot(
            @RequestBody(required = false) String rawBody,
            @RequestHeader Map<String, String> headers) {

        return processMessage(rawBody, headers, "ROOT");
    }



    /**
     * 统一处理逻辑
     */
    private Map<String, Object> processMessage(String rawBody,
                                               Map<String, String> headers,
                                               String endpoint) {

//        // 时间
//        log.info("📅 时间: {}", LocalDateTime.now().format(
//                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
//        ));
//
//        // Headers
//        log.info("📋 Headers:");
//        headers.forEach((key, value) -> {
//            if (!key.toLowerCase().contains("auth")) {
//                log.info("   {}: {}", key, value);
//            } else {
//                log.info("   {}: ***", key);
//            }
//        });

        // Body
        log.info("📦 Request Body:");
        if (rawBody != null && !rawBody.isEmpty()) {
            try {
                LLBotMessageBean llBotMessageBean=new Gson().fromJson(rawBody,LLBotMessageBean.class);
                log.info("{}", new Gson().toJson(llBotMessageBean));
                if (llBotMessageBean.post_type.equals("message")){
                    if (llBotMessageBean.message_type.equals("group")){
                        if (llBotMessageBean.message.get(0).type.equals("text")){

                            System.out.println("text "+llBotMessageBean.message.get(0).data.text);
                            GroupMessageDAO groupMessageDAO = new GroupMessageDAO();
                            groupMessageDAO.insertGroupMessage(new SqlGroupMessageBean(llBotMessageBean.group_id,
                                    llBotMessageBean.user_id,
                                    llBotMessageBean.sender.nickname,
                                    llBotMessageBean.message.get(0).data.text,
                                    llBotMessageBean.time));
                            CommandHandle.handleCommand(llBotMessageBean.message.get(0).data.text,llBotMessageBean.group_id,llBotMessageBean.sender.user_id, new CommandHandle.CommandHandlerCallback() {
                                @Override
                                public void onSuccess(String text) {
                                    MessageHandle.sendGroupMessage(llBotMessageBean.group_id,text);
                                }

                                @Override
                                public void onFailure(String text) {
                                    MessageHandle.sendGroupMessage(llBotMessageBean.group_id,text);
                                }
                            });
                            if (llBotMessageBean.group_id==1009623489) {
                                HttpUtil.sendAiMessage(llBotMessageBean.message.get(0).data.text,
                                        llBotMessageBean.group_id,
                                        llBotMessageBean.user_id);
                            }
                        }
                        if (llBotMessageBean.message.get(0).type.equals("forward")){
                            System.out.println("forward");
                            List<Long> groupList=new RegisterDAO().findAllGroupRegister();
                            System.out.println("groupList "+groupList.size());
                            // 过滤掉当前群，然后转发
                            groupList.stream()
                                    .filter(group_id -> !group_id.equals(llBotMessageBean.group_id))  // 排除当前群
                                    .forEach(group_id -> {
                                        System.out.println("转发到群: " + group_id);
                                        MessageHandle.forwardSingleMessageGroup(llBotMessageBean.message_id, group_id);
                                    });

                        }
                        if (llBotMessageBean.message.get(0).type.equals("reply")){
                            System.out.println("检测到回复");
                            if (llBotMessageBean.message.get(1).type.equals("text")&&llBotMessageBean.message.get(1).data.text.equals("识图")){
                                HttpUtil.getMessageDetail(llBotMessageBean.message.get(0).data.id, new Consumer<LLBotMessageDetailBean>() {
                                    @Override
                                    public void accept(LLBotMessageDetailBean llBotMessageDetailBean) {
                                        if (llBotMessageDetailBean.getBean().message.get(0).type.equals("image")){
                                            MessageHandle.sendGroupMessage(llBotMessageBean.group_id,"识别中,请稍后");
                                            HttpUtil.searchPhoto(llBotMessageDetailBean.getBean().message.get(0).data.url,llBotMessageBean.group_id,0,llBotMessageBean.message_id);
                                        }else{
                                            System.out.println("不是图片");
                                        }
                                    }
                                });

                            }

                        }
                    } else if (llBotMessageBean.message_type.equals("private")) {
                        if (llBotMessageBean.message.get(0).type.equals("text")){
                            PrivateCommandHandle.handlePrivateCommand(llBotMessageBean.message.get(0).data.text, llBotMessageBean.user_id, new PrivateCommandHandle.PrivateCommandHandleInterface() {
                                @Override
                                public void success(long user_id) {
                                    return;
                                }

                                @Override
                                public void fail(long user_id) {
                                    return;
                                }
                            });

                        }
                        if (llBotMessageBean.message.get(0).type.equals("reply")){
                            System.out.println("检测到回复");
                            if (llBotMessageBean.message.get(1).type.equals("text")&&llBotMessageBean.message.get(1).data.text.equals("识图")){
                                HttpUtil.getMessageDetail(llBotMessageBean.message.get(0).data.id, new Consumer<LLBotMessageDetailBean>() {
                                    @Override
                                    public void accept(LLBotMessageDetailBean llBotMessageDetailBean) {
                                        if (llBotMessageDetailBean.getBean().message.get(0).type.equals("image")){
                                            MessageHandle.sendGroupMessage(llBotMessageBean.user_id,"识别中,请稍后");
                                            HttpUtil.searchPhoto(llBotMessageDetailBean.getBean().message.get(0).data.url,0,llBotMessageBean.user_id,llBotMessageBean.message_id);
                                        }else{
                                            System.out.println("不是图片");
                                        }
                                    }
                                });

                            }

                        }
                    }
                } else if (llBotMessageBean.post_type.equals("request")) {
                    if (llBotMessageBean.request_type.equals("friend")){
                        System.out.println("friend "+llBotMessageBean.user_id);
                        JsonObject jsonObject=new JsonObject();
                        jsonObject.addProperty("flag","string");
                        jsonObject.addProperty("approve",true);
                        jsonObject.addProperty("remark","string");
                        
                        new AsyncHttpUtil().postJson(Api.llbot_set_friend_add_request(), new Gson().toJson(jsonObject), new Consumer<AsyncHttpUtil.HttpResponse>() {
                            @Override
                            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                                System.out.println("添加好友请求响应: " + httpResponse.getBody());
                            }
                        });
                    }
                }



            } catch (Exception e) {
                throw new RuntimeException("处理消息时出错", e);
            }
        } else {
            log.info("(空)");
        }


        // 返回
        Map<String, Object> response = new HashMap<>();
        response.put("status", "ok");
        response.put("code", 0);
        response.put("message", "已接收");
        response.put("endpoint", endpoint);
        response.put("timestamp", System.currentTimeMillis());

        return response;
    }


}