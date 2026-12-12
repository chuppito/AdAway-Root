package fr.chuppito.adawayroot;

import android.content.Context;
import android.net.*;
import android.os.CancellationSignal;
import android.os.SystemClock;
import org.xbill.DNS.ARecord;
import org.xbill.DNS.AAAARecord;
import org.xbill.DNS.Message;
import org.xbill.DNS.Section;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

final class Probe {
    static { System.loadLibrary("dnsprobe"); }
    static native String lookup(String host, boolean ipv6);
    final ConnectivityManager cm;
    final Consumer<String> log;
    final Network net;
    final ExecutorService blocking = Executors.newFixedThreadPool(2);
    static final int FRESH = DnsResolver.FLAG_NO_CACHE_LOOKUP | DnsResolver.FLAG_NO_CACHE_STORE;
    Probe(Context context, Consumer<String> log) {
        this.log = log;
        cm = context.getSystemService(ConnectivityManager.class);
        net = cm.getActiveNetwork();
    }
    static String domain(String s) {
        String d=IDN.toASCII(s.trim(), IDN.USE_STD3_ASCII_RULES).toLowerCase(Locale.ROOT);
        if (d.endsWith(".")) d=d.substring(0,d.length()-1);
        if (d.length()>253 || !d.contains(".") || d.contains("..") || d.startsWith(".")
                || d.matches("[0-9.]+")) throw new IllegalArgumentException();
        return d;
    }
    void run(String extra, boolean root) throws Exception {
        try {
            Set<String> names=new LinkedHashSet<>(Arrays.asList("d.applovin.com","ms.applovin.com",
                    "pagead2.googlesyndication.com","google.com","example.org"));
            if (!extra.isEmpty()) names.add(extra);
            log.accept("AdAway Root "+BuildConfig.VERSION_NAME+" · base "+BuildConfig.ADAWAY_BASE+
                "\n"+new Date()+" · Android "+android.os.Build.VERSION.RELEASE+" · SDK "+android.os.Build.VERSION.SDK_INT+
                "\nUID "+android.os.Process.myUid()+" · PID "+android.os.Process.myPid()+
                "\nRéseau par défaut "+net+" · processus lié à "+cm.getBoundNetworkForProcess());
            LinkProperties props=cm.getLinkProperties(net);
            NetworkCapabilities cap=cm.getNetworkCapabilities(net);
            if(props!=null) log.accept("Interface "+props.getInterfaceName()+" · DNS "+props.getDnsServers()+
                    "\nDNS privé "+(props.isPrivateDnsActive()?"actif":"inactif")+" · VPN "+
                    (cap==null?"inconnu":cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN)?"actif":"inactif"));
            log.accept("Bloqué = boucle locale ou adresse nulle. Non bloqué = autre IP observée, sans preuve de connexion. Erreurs, absence et réponses mixtes restent indéterminées.");
            timedHosts(names,false);
            if(root) timedHosts(names,true); else log.accept("netd · lecture root non demandée");
            if(net==null) {log.accept("Aucun réseau actif. Résolutions indéterminées.");return;}
            for(String name:names) {
                log.accept("\n◆ "+name);
                for(boolean v6:new boolean[]{false,true}){
                    String family=v6?"AAAA":"A";
                    measure("getaddrinfo "+family,()->{
                        String ips=lookup(name,v6);
                        if(ips.startsWith("EAI")) throw new IOException(ips);
                        List<InetAddress> list=new ArrayList<>();
                        if(!ips.isEmpty()) for(String ip:ips.split(" ")) list.add(InetAddresses.parseNumericAddress(ip));
                        return classify(list);
                    });
                }
                measure("InetAddress A + AAAA",()->classify(Arrays.asList(InetAddress.getAllByName(name))));
                for(int type:new int[]{1,28}) for(int flags:new int[]{0,FRESH}) for(boolean raw:new boolean[]{false,true}){
                    String label="DnsResolver."+(raw?"rawQuery":"query")+(type==1?" A":" AAAA")+
                            (flags==0?" · normal":" · sans cache local");
                    measure(label,()->resolve(name,type,flags,raw));
                }
            }
        } finally { blocking.shutdownNow(); }
    }
    void timedHosts(Set<String> names,boolean root) throws InterruptedException {
        String title=root?"netd via /proc/PID/root":"Processus · /system/etc/hosts";
        Future<String> f=blocking.submit(()->hosts(names,root));
        try {log.accept(title+" · "+f.get(35,TimeUnit.SECONDS));}
        catch(ExecutionException e){log.accept(title+" · indisponible · "+e.getCause());}
        catch(TimeoutException e){log.accept(title+" · délai dépassé");}
        finally {f.cancel(true);}
    }
    static String hosts(Set<String> names,boolean root) throws Exception {
        java.lang.Process p=null;
        ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
        try {
            InputStream stream;
            if(root){
                p=new ProcessBuilder("su","-c","set -- $(pidof netd); [ $# = 1 ] || exit 2; exec cat /proc/$1/root/system/etc/hosts")
                    .redirectErrorStream(true).start();
                java.lang.Process child=p;
                timer.schedule(()->child.destroyForcibly(),30,TimeUnit.SECONDS);
                stream=p.getInputStream();
            } else stream=new FileInputStream("/system/etc/hosts");
            int count=0;
            Map<String,Set<String>> hits=new LinkedHashMap<>();
            try(BufferedReader r=new BufferedReader(new InputStreamReader(stream),65536)){
                String line;
                while((line=r.readLine())!=null){
                    count++;
                    if(Thread.interrupted()) throw new InterruptedException();
                    int cut=line.indexOf('#');
                    StringTokenizer tokens=new StringTokenizer(cut<0?line:line.substring(0,cut));
                    if(!tokens.hasMoreTokens()) continue;
                    String ip=tokens.nextToken();
                    while(tokens.hasMoreTokens()){
                        String host=tokens.nextToken().toLowerCase(Locale.ROOT);
                        if(names.contains(host)) hits.computeIfAbsent(host,k->new LinkedHashSet<>()).add(ip);
                    }
                }
            }
            if(p!=null && p.waitFor()!=0) throw new IOException("su/netd · code "+p.exitValue());
            StringBuilder result=new StringBuilder(count+" lignes");
            for(String name:names) result.append("\n").append(name).append(" → ").append(hits.containsKey(name)?hits.get(name):"absent");
            return result.toString();
        } finally {
            if(p!=null) p.destroyForcibly();
            timer.shutdownNow();
        }
    }
    static String classify(List<InetAddress> addresses){
        Set<String> ips=new LinkedHashSet<>();
        boolean sink=false,other=false;
        for(InetAddress a:addresses){
            ips.add(a.getHostAddress());
            if(a.isAnyLocalAddress()||a.isLoopbackAddress()) sink=true; else other=true;
        }
        return (sink==other?"Indéterminé":sink?"Bloqué":"Non bloqué")+" · "+
                (ips.isEmpty()?"aucune adresse":String.join(", ",ips));
    }
    void measure(String label,Callable<String> action) throws InterruptedException {
        if(Thread.interrupted()) throw new InterruptedException();
        if(!net.equals(cm.getActiveNetwork())) throw new IllegalStateException("Réseau modifié, relancer le diagnostic");
        long start=SystemClock.elapsedRealtime();
        Future<String> f=blocking.submit(action);
        String result;
        try {result=f.get(10,TimeUnit.SECONDS);}
        catch(ExecutionException e){result="Indéterminé · "+e.getCause();}
        catch(TimeoutException e){result="Indéterminé · délai dépassé";}
        finally {f.cancel(true);}
        if(!net.equals(cm.getActiveNetwork())) throw new IllegalStateException("Réseau modifié pendant "+label);
        log.accept(label+" · "+(SystemClock.elapsedRealtime()-start)+" ms\n"+result);
    }
    static <T> DnsResolver.Callback<T> callback(CompletableFuture<T> result){
        return new DnsResolver.Callback<T>(){
            public void onAnswer(T answer,int rcode){
                if(rcode==0) result.complete(answer);
                else result.completeExceptionally(new IOException("RCODE "+rcode));
            }
            public void onError(DnsResolver.DnsException e){
                result.completeExceptionally(new IOException("DnsException "+e.code+" · "+e.getCause()));
            }
        };
    }
    String resolve(String name,int type,int flags,boolean raw) throws Exception{
        CancellationSignal cancel=new CancellationSignal();
        DnsResolver dns=DnsResolver.getInstance();
        try {
            List<InetAddress> ips=new ArrayList<>();
            if(raw){
                CompletableFuture<byte[]> result=new CompletableFuture<>();
                dns.rawQuery(net,name,1,type,flags,Runnable::run,cancel,callback(result));
                Message packet=new Message(result.get());
                if(packet.getRcode()!=0) throw new IOException("RCODE "+packet.getRcode());
                if(packet.getHeader().getFlag(org.xbill.DNS.Flags.TC)) throw new IOException("Réponse tronquée");
                for(org.xbill.DNS.Record rec:packet.getSection(Section.ANSWER)){
                    if(type==1 && rec instanceof ARecord a) ips.add(a.getAddress());
                    if(type==28 && rec instanceof AAAARecord a) ips.add(a.getAddress());
                }
            }else{
                CompletableFuture<List<InetAddress>> result=new CompletableFuture<>();
                dns.query(net,name,type,flags,Runnable::run,cancel,callback(result));
                ips=result.get();
            }
            return classify(ips)+" · RCODE 0";
        } finally {cancel.cancel();}
    }
}
