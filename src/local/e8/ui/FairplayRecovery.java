package local.e8.ui;
import android.os.SystemClock;
import java.util.WeakHashMap;
/** Recovery policy only; license validation remains in the original player. */
public final class FairplayRecovery {
 private static final WeakHashMap<Object,long[]> attempts=new WeakHashMap<Object,long[]>();
 private static final WeakHashMap<Object,Boolean> blocked=new WeakHashMap<Object,Boolean>();

 private static final WeakHashMap<Object, PositionBudget> stalled = new WeakHashMap<>();
 private static final class PositionBudget {
  final long item;
  final long position;
  int count;
  PositionBudget(long item, long position) { this.item = item; this.position = position; }
 }
 public static synchronized int onErrorAt(Object owner, Throwable error, boolean requested, long item, long position) {
  if (!matchesCode(error, -42668)) return onError(owner, error, requested);
  blocked.put(owner, Boolean.TRUE);
  if (!requested) return -1;
  PositionBudget budget = stalled.get(owner);
  if (budget == null || budget.item != item ||
      (position >= 0 && (budget.position < 0 || position - budget.position >= 5000))) {
   budget = new PositionBudget(item, position);
   stalled.put(owner, budget);
  }
  if (budget.count >= 2) {
   java.util.logging.Logger.getLogger("E8Playback").fine("fairplay42668 limited positionMs=" + position);
   return -1;
  }
  budget.count++;
  java.util.logging.Logger.getLogger("E8Playback").fine("fairplay42668 rebuild=" + budget.count + " positionMs=" + position);
  return 1;
 }
 public static synchronized int onError(Object owner,Throwable error,boolean requested){
  if(!matches(error)){blocked.remove(owner);return 0;}
  blocked.put(owner,Boolean.TRUE);
  if(!requested)return -1;
  long now=SystemClock.elapsedRealtime();long[] s=attempts.get(owner);
  if(s==null||now-s[0]>=60000){s=new long[]{now,0};attempts.put(owner,s);}
  if(s[1]>=2){java.util.logging.Logger.getLogger("E8Playback").fine("fairplayRecovery limited; reporting error");return -1;}
  s[1]++;java.util.logging.Logger.getLogger("E8Playback").fine("fairplayRecovery rebuild="+s[1]);return 1;
 }
 public static synchronized boolean allowOrdinaryRetry(Object owner){return !blocked.containsKey(owner);}
 public static boolean matches(Throwable error){return matchesCode(error, -42650);}
 private static boolean matchesCode(Throwable error,int component){
  for(int i=0;error!=null&&i<12;i++){
   if(error.getClass().getName().equals("com.apple.android.music.playback.model.DrmException")){
    try{return Integer.valueOf(-20).equals(error.getClass().getMethod("getErrorCode").invoke(error))&&Integer.valueOf(component).equals(error.getClass().getMethod("getComponentErrorCode").invoke(error));}catch(Exception ignored){return false;}
   }
   Throwable next=error.getCause();if(next==error)break;error=next;
  }return false;
 }
}
