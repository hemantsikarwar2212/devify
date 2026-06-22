package com.example.devify_backend.exception;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ApiError {

  private String message;
  private int status;
  private String timestamp;
}