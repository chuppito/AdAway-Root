package fr.chuppito.adawayroot;

import android.content.*;
import android.content.pm.PackageManager;
import android.net.*;
import android.os.*;
import javax.net.ssl.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

final class Comparison implements ServiceConnection {
    static final String HOST="d.applovin.com";
    static final String LAB="fr.chuppito.adawayroot.control";
    final CompletableFuture<Messenger> service=new CompletableFuture<>();
    final Context app;
    final ConnectivityManager cm;
    final Consumer<String> log;
    Comparison(Context app,Consumer<String> log){
        this.app=app;this.log=log;cm=app.getSystemService(ConnectivityManager.class);
    }
    @Override public void onServiceConnected(ComponentName n,IBinder b){service.complete(new Messenger(b));}
    @Override public void onServiceDisconnected(ComponentName n){service.completeExceptionally(new IllegalStateException("Témoin déconnecté"));}
    CompletableFuture<Bundle> sample(Messenger peer) throws Exception {
        CompletableFuture<Bundle> future=new CompletableFuture<>();
        Message m=Message.obtain(null,1);
        m.replyTo=new Messenger(new Handler(Looper.getMainLooper(),msg->{
            future.complete(msg.getData());return true;
        }));
        peer.send(m);
        return future;
    }
    void report(Bundle b,Network network){
        if(!network.toString().equals(b.getString("net"))||!network.toString().equals(b.getString("endNet"))||
                b.containsKey("error")||b.getInt("pid")==android.os.Process.myPid())
            throw new IllegalStateException("Témoin invalide ou réseau modifié");
        log.accept("Témoin standard · UID "+b.getInt("uid")+" · PID "+b.getInt("pid")+
                " · t="+b.getLong("start")+"–"+b.getLong("end")+" ms\ngetaddrinfo A "+b.getString("a")+
                "\nAAAA "+b.getString("aaaa")+"\nexample.org A "+b.getString("control"));
    }
    void verify(Network net){
        NetworkCapabilities cap=cm.getNetworkCapabilities(net);
        if(net==null||!net.equals(cm.getActiveNetwork())||cap==null||!cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN))
            throw new IllegalStateException("Réseau modifié, absent ou VPN actif");
    }
    void run(boolean root) throws Exception {
        Network net=cm.getActiveNetwork();
        verify(net);
        boolean lab=app.getPackageManager().checkSignatures(app.getPackageName(),LAB)==PackageManager.SIGNATURE_MATCH;
        Intent intent=new Intent().setClassName(lab?LAB:app.getPackageName(),WitnessService.class.getName());
        log.accept(HOST+" · réseau "+net+" · sans VPN · "+(lab?"deux APK de laboratoire":"deux processus du même APK, UID commun")+
                "\nChemin direct · UID "+android.os.Process.myUid()+" · PID "+android.os.Process.myPid());
        String before=root?RootCheck.inspect(Collections.emptySet()):"Empreinte netd non demandée";
        log.accept(before);
        if(!app.bindService(intent,this,Context.BIND_AUTO_CREATE))throw new IllegalStateException("Témoin indisponible");
        try{
            Messenger peer=service.get(8,TimeUnit.SECONDS);
            long start=SystemClock.elapsedRealtime();
            CompletableFuture<Bundle> first=sample(peer);
            CompletableFuture<List<InetAddress>> addresses=new CompletableFuture<>();
            CancellationSignal cancel=new CancellationSignal();
            try{
                DnsResolver.getInstance().query(net,HOST,1,Probe.FRESH,Runnable::run,cancel,Probe.callback(addresses));
                Bundle a=first.get(12,TimeUnit.SECONDS);
                report(a,net);
                List<InetAddress> ips=addresses.get(10,TimeUnit.SECONDS);
                log.accept("DnsResolver.query A · "+Probe.classify(ips));
                verify(net);
                boolean tls=false;
                for(InetAddress ip:ips){
                    if(!(ip instanceof Inet4Address)||ip.isAnyLocalAddress()||ip.isLoopbackAddress()||
                        ip.isSiteLocalAddress()||ip.isLinkLocalAddress()||ip.isMulticastAddress())continue;
                    try{
                        handshake(net,ip);
                        tls=true;
                        break;
                    }catch(java.io.IOException e){log.accept("Connexion "+ip+" · "+e);}
                }
                Bundle b=sample(peer).get(12,TimeUnit.SECONDS);
                report(b,net);
                verify(net);
                boolean loop="127.0.0.1".equals(a.getString("a"))&&"127.0.0.1".equals(b.getString("a"));
                boolean stable=a.getInt("uid")==b.getInt("uid")&&a.getInt("pid")==b.getInt("pid");
                log.accept("Fenêtre commune · t="+start+"–"+SystemClock.elapsedRealtime()+" ms\n"+
                        (stable&&loop&&tls?"Écart IPv4 et TLS confirmés pour ces témoins":"Critères simultanés non réunis")+
                        "\nExclusion transparente d’une application tierce : non démontrée.");
            }finally{cancel.cancel();}
        }finally{
            app.unbindService(this);
            if(root){
                String after=RootCheck.inspect(Collections.emptySet());
                log.accept("Après essai · "+after+"\nEmpreintes netd "+
                        (before.contains("/root/system/etc/hosts")&&before.equals(after)?"identiques aux deux instants":"non confirmées"));
            }
        }
    }
    void handshake(Network net,InetAddress ip) throws java.io.IOException {
        try(Socket tcp=net.getSocketFactory().createSocket()){
            tcp.connect(new InetSocketAddress(ip,443),4000);
            tcp.setSoTimeout(5000);
            SSLSocketFactory factory=(SSLSocketFactory)SSLSocketFactory.getDefault();
            try(SSLSocket tls=(SSLSocket)factory.createSocket(tcp,HOST,443,true)){
                SSLParameters params=tls.getSSLParameters();
                params.setEndpointIdentificationAlgorithm("HTTPS");
                tls.setSSLParameters(params);
                tls.setSoTimeout(5000);
                tls.startHandshake();
                log.accept("Connexion TLS validée · "+ip.getHostAddress()+":443 · "+tls.getSession().getProtocol()+
                        " · aucun appel HTTP");
            }
        }
    }
}
