package org.sk.sksite.bean;

public class LLBotMessageDetailBean {
    private String status;
    private int retcode;
    private LLBotMessageBean data;

    public LLBotMessageDetailBean(String status, int retcode, LLBotMessageBean bean) {
        this.status = status;
        this.retcode = retcode;
        this.data = bean;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getRetcode() {
        return retcode;
    }

    public void setRetcode(int retcode) {
        this.retcode = retcode;
    }

    public LLBotMessageBean getBean() {
        return data;
    }

    public void setBean(LLBotMessageBean bean) {
        this.data = bean;
    }
}
