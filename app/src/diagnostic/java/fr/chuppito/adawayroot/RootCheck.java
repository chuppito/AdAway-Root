package fr.chuppito.adawayroot;

import com.topjohnwu.superuser.CallbackList;
import com.topjohnwu.superuser.Shell;
import java.io.*;
import java.util.*;

final class RootCheck {
    // All shell input is fixed. Never interpolate a hostname or an application identifier.
    static final String NETD="set -- $(pidof netd); [ $# = 1 ] && [ -r /proc/$1/root/system/etc/hosts ]";
    static final String INFO="id -u; command -v su; su -v 2>/dev/null; "+
            "if [ -d /data/adb/ksu ]; then echo 'KernelSU : répertoire présent (édition à confirmer)'; "+
            "else echo 'KernelSU : non identifié'; fi; "+
            "for m in zygisksu bindhosts; do d=/data/adb/modules/$m; echo \"$m :\"; "+
            "if [ -r $d/module.prop ]; then grep -E '^(name|version)=' $d/module.prop; "+
            "if [ -e $d/disable ] || [ -e $d/remove ]; then echo 'désactivation ou retrait demandé'; "+
            "else echo 'installé, chargement non vérifié'; fi; else echo 'absent ou inaccessible'; fi; done";
    static String visible(){
        String path=System.getenv("PATH");
        if(path!=null) for(String part:path.split(":")){
            File f=new File(part,"su");
            if(f.canExecute()) return f.toString();
        }
        return "aucun fichier exécutable dans PATH (test indicatif)";
    }
    static String inspect(Set<String> names) throws IOException {
        StringBuilder text=new StringBuilder("UID application "+android.os.Process.myUid()+
                " · su avant demande : "+visible()+"\n");
        try(Shell shell=Shell.Builder.create().setTimeout(15).build()){
            if(!shell.isRoot()) return text+"libsu : aucun shell root autorisé. Vérifier le profil superutilisateur de fr.chuppito.adawayroot dans KernelSU-Next, puis rouvrir l’application. Aucun contournement.";
            List<String> info=new ArrayList<>();
            shell.newJob().add(INFO).to(info).exec();
            if(info.isEmpty()||!"0".equals(info.get(0))) return text+"UID 0 non confirmé. Lecture annulée.";
            text.append("libsu · UID 0 confirmé\n").append(String.join("\n",info.subList(1,info.size())));
            String path=" /proc/$1/root/system/etc/hosts";
            List<String> digest=new ArrayList<>();
            if(!shell.newJob().add(NETD+" && sha256sum"+path).to(digest).exec().isSuccess()||digest.isEmpty())
                return text+"\nnetd : PID unique, accès ou empreinte indisponible. Profil ou politique système à vérifier.";
            String before=digest.get(0);
            text.append("\nnetd · ").append(before);
            if(names.isEmpty())return text.toString();
            Map<String,Set<String>> entries=new LinkedHashMap<>();
            int[] count={0};
            CallbackList<String> lines=new CallbackList<String>(Runnable::run){
                @Override public void onAddElement(String line){
                    count[0]++;
                    StringTokenizer it=new StringTokenizer(line);
                    if(!it.hasMoreTokens())return;
                    String ip=it.nextToken();
                    while(it.hasMoreTokens()){
                        String host=it.nextToken().toLowerCase(Locale.ROOT);
                        if(host.startsWith("#"))break;
                        if(names.contains(host)) entries.computeIfAbsent(host,k->new LinkedHashSet<>()).add(ip);
                    }
                }
            };
            if(!shell.newJob().add(NETD+" && cat"+path).to(lines).exec().isSuccess())
                return text+"\nLecture incomplète, résultats écartés.";
            digest.clear();
            if(!shell.newJob().add(NETD+" && sha256sum"+path).to(digest).exec().isSuccess()||
                    digest.isEmpty()||!before.equals(digest.get(0)))return text+"\nVue modifiée pendant la lecture. Recommencer.";
            text.append("\n").append(count[0]).append(" lignes · empreinte stable pendant la lecture");
            for(String host:names){
                List<String> v4=new ArrayList<>(),v6=new ArrayList<>();
                for(String ip:entries.getOrDefault(host,Collections.emptySet()))(ip.contains(":")?v6:v4).add(ip);
                text.append("\n").append(host).append(" · IPv4 ").append(v4).append(" · IPv6 ").append(v6);
            }
            return text.toString();
        }catch(RuntimeException e){return text+"libsu indisponible · "+e.getClass().getSimpleName()+" · vérifier le profil KernelSU-Next";}
    }
}
