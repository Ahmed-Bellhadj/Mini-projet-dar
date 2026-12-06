package com.campusflow.util;
import java.io.*; import java.util.*;
public final class AppConfig { private static final Properties P=new Properties(); static {try(InputStream in=AppConfig.class.getResourceAsStream("/application.properties")){P.load(in);}catch(Exception e){throw new IllegalStateException(e);}} private AppConfig(){} public static String get(String k){return System.getProperty(k,P.getProperty(k));} public static int port(String k){return Integer.parseInt(get(k));} }
