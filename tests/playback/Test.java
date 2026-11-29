import local.e8.ui.LeaseRecovery;
import com.apple.android.music.playback.drm.exceptions.DrmLicenseKeyException;
public class Test{
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  Throwable lease=new Exception(new java.io.IOException(new DrmLicenseKeyException(-84,"Unable to prepare Lease")));
  Object owner=new Object();
  check(!LeaseRecovery.shouldRetry(owner,lease,false));
  check(!LeaseRecovery.shouldRetry(owner,new java.io.IOException("network"),true));
  check(!LeaseRecovery.shouldRetry(owner,new DrmLicenseKeyException(-100,"Unable to prepare Lease"),true));
  check(!LeaseRecovery.shouldRetry(owner,new DrmLicenseKeyException(-84,"subscription expired"),true));
  check(LeaseRecovery.shouldRetry(owner,lease,true));
  check(LeaseRecovery.shouldRetry(owner,lease,true));
  check(!LeaseRecovery.shouldRetry(owner,lease,true));
  check(LeaseRecovery.shouldRetry(new Object(),lease,true));
  Object focus=new Object();check(LeaseRecovery.shouldRetry(focus,lease,true));
  check(!LeaseRecovery.takeFocusRestore(focus,0));
  check(LeaseRecovery.takeFocusRestore(focus,1));
  check(!LeaseRecovery.takeFocusRestore(focus,1));
  check(LeaseRecovery.shouldRetry(focus,lease,true));
  check(!LeaseRecovery.takeFocusRestore(focus,2));
  check(!LeaseRecovery.takeFocusRestore(focus,1));
  System.out.println("PASS wrapped error, paused exclusion, unrelated error exclusion, bounded retry and independent player state");
 }
}
