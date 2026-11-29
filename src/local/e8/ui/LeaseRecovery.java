package local.e8.ui;
import android.os.SystemClock;
import java.util.WeakHashMap;
public final class LeaseRecovery {
 private static final WeakHashMap<Object,Long> pending=new WeakHashMap<Object,Long>();
 private static final WeakHashMap<Object,long[]> attempts=new WeakHashMap<Object,long[]>();
 public static synchronized boolean shouldRetry(Object owner,Throwable error,boolean requested){
  if(!requested||owner==null||!isLeasePreparationFailure(error))return false;
  long now=SystemClock.elapsedRealtime();
  long[] state=attempts.get(owner);
  if(state==null||now-state[0]>=60000){state=new long[]{now,0};attempts.put(owner,state);}
  if(state[1]>=2){java.util.logging.Logger.getLogger("E8Playback").fine("leaseRecovery limited");return false;}
  state[1]++;
  pending.put(owner,now);
  java.util.logging.Logger.getLogger("E8Playback").fine("leaseRecovery attempt="+state[1]);
  return true;
 }
 public static synchronized boolean takeFocusRestore(Object owner,int state){
  if(state==2){pending.remove(owner);return false;}
  if(state!=1)return false;
  Long since=pending.remove(owner);
  return since!=null&&SystemClock.elapsedRealtime()-since<15000;
 }
 public static synchronized void armFocus(Object owner){pending.put(owner,SystemClock.elapsedRealtime());}
 public static synchronized void cancel(Object owner){pending.remove(owner);}
 public static boolean isLeasePreparationFailure(Throwable error){
  for(int i=0;error!=null&&i<12;i++){
   if(error.getClass().getName().equals("com.apple.android.music.playback.drm.exceptions.DrmLicenseKeyException")){
    try{
     Object code=error.getClass().getMethod("getErrorCode").invoke(error);
     if(Integer.valueOf(-84).equals(code)&&"Unable to prepare Lease".equals(error.getMessage()))return true;
    }catch(Exception ignored){}
   }
   Throwable next=error.getCause();if(next==error)break;error=next;
  }
  return false;
 }
}
