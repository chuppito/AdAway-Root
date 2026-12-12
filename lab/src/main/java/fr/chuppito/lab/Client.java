package fr.chuppito.lab;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import java.net.*;
import java.util.Arrays;
import java.io.*;

public class Client extends Activity {
    static { System.loadLibrary("witness"); }
    static native String address(boolean v6);
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        TextView t=new TextView(this);
        t.setText(getPackageName()+" · localhost");
        setContentView(t);
        startService(new Intent(this,Secondary.class));
        observe();
    }
    static void observe(){
        new Thread(()->{
            for(int i=0;i<12;i++){
                String id=Application.getProcessName()+" UID="+android.os.Process.myUid()+" PID="+android.os.Process.myPid()+" round="+i;
                HttpURLConnection c=null;
                try{
                    id+=" Java="+Arrays.toString(InetAddress.getAllByName("localhost"))+" A="+address(false)+" AAAA="+address(true);
                    c=(HttpURLConnection)new URL("http://localhost:38764/alpha3").openConnection();
                    c.setConnectTimeout(1500); c.setReadTimeout(1500);c.setInstanceFollowRedirects(false);
                    try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream()))){
                        Log.i("LabDNS",id+" HTTP="+c.getResponseCode()+" body="+r.readLine());
                    }
                }catch(IOException e){Log.i("LabDNS",id+" failure="+e.getClass().getSimpleName());}
                finally{if(c!=null)c.disconnect();}
                try{Thread.sleep(1000);}catch(InterruptedException e){return;}
            }
        }).start();
    }
}
