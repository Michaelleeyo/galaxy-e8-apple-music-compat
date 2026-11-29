package com.apple.android.music.playback.model;
public class DrmException extends Exception {
 private final int code,component;
 public DrmException(int c,int d){code=c;component=d;}
 public int getErrorCode(){return code;}
 public int getComponentErrorCode(){return component;}
}
