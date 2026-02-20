package org.sk.sksite.task;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.sk.sksite.Api;
import org.sk.sksite.bean.DayBean;
import org.sk.sksite.util.AsyncHttpUtil;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.function.Consumer;

@Component
public class ScheduledTasks {

    /**
     * 每天中午12点执行
     * cron表达式：秒 分 时 日 月 周
     */
    @Scheduled(cron = "0 0 12 * * ?")
    public void executeAtNoon() {
        System.out.println("中午12点任务执行: " + LocalDateTime.now());
        // 在这里写你的业务逻辑
        new AsyncHttpUtil().get(Api.API_DAYLY, new Consumer<AsyncHttpUtil.HttpResponse>() {
            @Override
            public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                JsonObject jsonObject=new JsonObject();
                jsonObject.addProperty("no_cache", true);
                DayBean dayBean = new Gson().fromJson(httpResponse.getBody(), DayBean.class);
                new AsyncHttpUtil().postJson(Api.llbot_get_group_list(), new Gson().toJson(jsonObject), new Consumer<AsyncHttpUtil.HttpResponse>() {
                    @Override
                    public void accept(AsyncHttpUtil.HttpResponse httpResponse) {
                        System.out.println(httpResponse.getBody());
                    }
                });


            }
        });
    }
}