package com.fci.employee.api;

public record LoadUserResponse(String code, String message, RemoteUser data) {
}