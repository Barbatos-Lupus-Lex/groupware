package com.groupware.account.service;

public record LoggedInUserResponse(String loginId, Employee employee) {

    public record Employee(String name, String departmentName) {
    }
}
