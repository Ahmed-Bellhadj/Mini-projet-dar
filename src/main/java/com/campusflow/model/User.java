package com.campusflow.model;
public record User(long id,String username,String passwordHash,String fullName,String email,UserRole role,boolean active) {}
