package org.sk.sksite.bean;

public class SqlPrivateMessageBean {
    private int id;
    private long user_id;
    private long belong_id;
    private String text;

    public SqlPrivateMessageBean() {
    }

    public SqlPrivateMessageBean(long user_id, long belong_id, String text) {
        this.user_id = user_id;
        this.belong_id = belong_id;
        this.text = text;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public long getUser_id() {
        return user_id;
    }

    public void setUser_id(long user_id) {
        this.user_id = user_id;
    }

    public long getBelong_id() {
        return belong_id;
    }

    public void setBelong_id(long belong_id) {
        this.belong_id = belong_id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
