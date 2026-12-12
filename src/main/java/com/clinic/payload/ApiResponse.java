package com.clinic.payload;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success,String message,T data,String errorCode,Map<String,String> errors,Instant timestamp) {

 public static <T> ApiResponse<T> success(String message,T data){
    return new ApiResponse<>(true,message,data,null,null,Instant.now());
  }

  public static <T> ApiResponse<T> error(String message,String code,Map<String,String> errors){
    return new ApiResponse<>(false,message,null,code,errors,Instant.now());
  }
}