package com.campusflow.client; import java.util.*; public record ClientSession(String token,Map<String,Object> user){public String role(){return String.valueOf(user.get("role"));}}
