package com.example.devify_backend.auth.dto;
public class LogoutDeviceRequest {
  
  private Long sessionId;

  public LogoutDeviceRequest() {}

  public LogoutDeviceRequest(Long sessionId) {
    this.sessionId = sessionId;
  }

  public Long getSessionId() {
    return sessionId;
  }

  public void setSessionId(Long sessionId) {
    this.sessionId = sessionId;
  }
}
