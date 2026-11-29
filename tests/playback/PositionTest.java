import local.e8.ui.FairplayRecovery;
import com.apple.android.music.playback.model.DrmException;
public class PositionTest {
 public static void main(String[] args) {
  Object player = new Object();
  Throwable error = new Exception(new DrmException(-20,-42668));
  long[] positions = {84641,84644,84641,84641,91000,91000};
  int[] expected = {-1,1,1,-1,1,1};
  for(int i=0;i<positions.length;i++)
   if(FairplayRecovery.onErrorAt(player,error,i!=0,i==5?2:1,positions[i])!=expected[i]) throw new AssertionError(i);
  if(FairplayRecovery.allowOrdinaryRetry(player)) throw new AssertionError();
  System.out.println("Position budget PASS");
 }
}
