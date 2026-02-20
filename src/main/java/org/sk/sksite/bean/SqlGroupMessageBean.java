package org.sk.sksite.bean;

public class SqlGroupMessageBean {
    public  long group_id = 0;
    public  long user_id=0;
    public  String nickname="";
    public  String text="";
    public  long time=0;

    public SqlGroupMessageBean() {
    }

    public SqlGroupMessageBean(long group_id, long user_id, String nickname, String text, long time) {
        this.group_id = group_id;
        this.user_id = user_id;
        this.nickname = nickname;
        this.text = text;
        this.time = time;
    }

    public long getTime() {
        return time;
    }

    public void setTime(long time) {
        this.time = time;
    }

    public  long getGroup_id() {
        return group_id;
    }

    public  void setGroup_id(long group_id) {
        this.group_id = group_id;
    }

    public  long getUser_id() {
        return user_id;
    }

    public  void setUser_id(long user_id) {
        this.user_id = user_id;
    }

    public  String getNickname() {
        return nickname;
    }

    public  void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public  String getText() {
        return text;
    }

    public  void setText(String text) {
        this.text = text;
    }
}
