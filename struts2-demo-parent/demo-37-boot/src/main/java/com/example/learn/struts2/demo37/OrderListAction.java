package com.example.learn.struts2.demo37;

import java.util.List;

/** 命名空间 {@code /orders} 下的只读 action，只允许 GET。 */
public class OrderListAction {

    public String execute() {
        return "success";
    }

    public List<String> getOrders() {
        return List.of("ORD-001", "ORD-002", "ORD-003");
    }
}
