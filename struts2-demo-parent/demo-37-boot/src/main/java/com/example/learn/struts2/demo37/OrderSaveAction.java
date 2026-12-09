package com.example.learn.struts2.demo37;

/** 命名空间 {@code /orders} 下的保存 action，只允许 POST。 */
public class OrderSaveAction {

    private String id;

    public String execute() {
        return "success";
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }
}
