package fr.chuppito.lab;

import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import java.net.*;
import java.util.*;

public final class RoutingTest extends Instrumentation {
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){
        Bundle out=new Bundle();
        if(!"fr.chuppito.lab.first".equals(getTargetContext().getPackageName())){
            finish(0,out);return;
        }
        ProxySelector old=ProxySelector.getDefault();
        try{
            ProxySelector.setDefault(new ProxySelector(){
                public List<Proxy> select(URI u){
                    android.util.Log.i("LabDNS","selector "+u);
                    if("http".equals(u.getScheme()) && "localhost".equals(u.getHost()) &&
                            u.getPort()==38764)
                        return Collections.singletonList(new Proxy(Proxy.Type.HTTP,new InetSocketAddress("10.0.2.2",38765)));
                    return old==null?Collections.singletonList(Proxy.NO_PROXY):old.select(u);
                }
                public void connectFailed(URI u,SocketAddress a,java.io.IOException e){}
            });
            try(Socket check=new Socket()){
                check.connect(new InetSocketAddress("10.0.2.2",38765),2000);
                android.util.Log.i("LabDNS","fixture TCP ready");
            }catch(java.io.IOException e){android.util.Log.i("LabDNS","fixture unavailable "+e);}
            startActivitySync(new Intent(getTargetContext(),Client.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            Thread.sleep(14500);
            out.putString("result","finished");
        }catch(Exception e){out.putString("error",e.toString());}
        finally{ProxySelector.setDefault(old);finish(-1,out);}
    }
}
