package fr.chuppito.adawayroot;

import android.app.Service;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.os.*;
import java.util.concurrent.*;

public final class WitnessService extends Service {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    @Override public IBinder onBind(Intent intent){
        return new Messenger(new Handler(Looper.getMainLooper(),msg->{
            Messenger client=msg.replyTo;
            if(client==null||msg.what!=1)return true;
            worker.execute(()->{
                Bundle b=new Bundle();
                b.putInt("uid",android.os.Process.myUid());
                b.putInt("pid",android.os.Process.myPid());
                b.putLong("start",SystemClock.elapsedRealtime());
                ConnectivityManager cm=getSystemService(ConnectivityManager.class);
                b.putString("net",String.valueOf(cm.getActiveNetwork()));
                try{
                    b.putString("a",Probe.lookup(Comparison.HOST,false));
                    b.putString("aaaa",Probe.lookup(Comparison.HOST,true));
                    b.putString("control",Probe.lookup("example.org",false));
                }catch(LinkageError|RuntimeException e){b.putString("error",e.toString());}
                b.putString("endNet",String.valueOf(cm.getActiveNetwork()));
                b.putLong("end",SystemClock.elapsedRealtime());
                Message reply=Message.obtain(null,1);
                reply.setData(b);
                try{client.send(reply);}catch(RemoteException ignored){}
            });
            return true;
        })).getBinder();
    }
    @Override public void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
