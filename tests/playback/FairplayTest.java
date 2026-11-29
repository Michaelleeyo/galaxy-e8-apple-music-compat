import local.e8.ui.FairplayRecovery;
import com.apple.android.music.playback.model.DrmException;
public class FairplayTest {
 static void check(boolean v){if(!v)throw new AssertionError();}
 public static void main(String[] args){
 Object owner=new Object();Throwable failure=new Exception(new DrmException(-20,-42650));
 check(FairplayRecovery.onError(owner,failure,false)==-1);
 check(FairplayRecovery.onError(owner,failure,true)==1);
 check(!FairplayRecovery.allowOrdinaryRetry(owner));
 check(FairplayRecovery.onError(owner,failure,true)==1);
 check(FairplayRecovery.onError(owner,failure,true)==-1);
 check(FairplayRecovery.onError(new Object(),failure,true)==1);
 check(FairplayRecovery.onError(owner,new DrmException(-20,-1),true)==0);
 check(FairplayRecovery.allowOrdinaryRetry(owner));
 check(FairplayRecovery.onError(owner,failure,true)==-1);
 check(!FairplayRecovery.matches(new Exception("-42650")));
 check(!FairplayRecovery.matches(new DrmException(-84,-42650)));
 System.out.println("PASS exact error, pause, wrapped exception, two attempts, fallback suppression, owner isolation, no count reset");
 }
}
