package com.apple.android.music.playback.drm.exceptions;
public class DrmLicenseKeyException extends java.io.IOException {
 private final int code;
 public DrmLicenseKeyException(int c,String msg){super(msg);code=c;}
 public int getErrorCode(){return code;}
}
