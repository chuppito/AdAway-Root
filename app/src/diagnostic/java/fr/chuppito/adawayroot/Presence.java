package fr.chuppito.adawayroot;

import java.util.*;
import java.util.regex.*;

final class Presence {
    private static final Pattern LOG=Pattern.compile(
        "(\\d{10})\\.\\d+\\s+(\\d+)\\s+\\d+\\s+I\\s+(LabDNS|AwrLab4)\\s*:\\s+(.*)");
    static String evaluate(List<String> lines,int a,int b,long now,long uptime) {
        if(lines.isEmpty() || !lines.get(0).matches("[CS] "+a+" "+b+" [0-9]{10}") ||
            a==b || a<10000 || b<10000 || a>19999 || b>19999)
            return "Session absente ou identités incompatibles.";
        String mode=lines.get(0).substring(0,1);
        long stamp=Long.parseLong(lines.get(0).substring(14));
        if(now<stamp || now-stamp>=600 || now-stamp>=uptime) return "Session expirée ou horloge incohérente.";
        String[] clients=new String[4], marks=new String[4];
        boolean conflict=false;
        for(String line:lines) {
            Matcher m=LOG.matcher(line.trim());
            if(!m.matches()) continue;
            long time=Long.parseLong(m.group(1));
            if(time<stamp || time>now) continue;
            String pid=m.group(2), body=m.group(4);
            boolean marker=m.group(3).equals("AwrLab4");
            boolean matched=false;
            for(int i=0;i<4;i++) {
                int uid=i<2?a:b;
                String name="fr.chuppito.lab."+(i<2?"first":"second")+(i%2==0?"":":worker");
                String expected="v4 "+stamp+" "+mode+" "+(i<2?"A":"B")+(i%2==0?" M ":" W ")+uid+" "+pid;
                if(marker ? !body.equals(expected) : !body.startsWith(name+" UID="+uid+" PID="+pid+" round=0 ")) continue;
                String[] out=marker?marks:clients;
                if(out[i]!=null) conflict=true;
                out[i]=pid;
                matched=true;
            }
            if(marker && !matched) conflict=true;
        }
        StringBuilder report=new StringBuilder("Session "+lines.get(0)+"\n");
        Set<String> seen=new HashSet<>();
        for(int i=0;i<4;i++) {
            report.append(i<2?"A":"B").append(i%2==0?" principal":" worker")
                .append(" · PID client ").append(clients[i]==null?"absent":clients[i])
                .append(" · PID module ").append(marks[i]==null?"absent":marks[i]).append('\n');
            if(clients[i]==null || !seen.add(clients[i]) ||
                (i<2 || mode.equals("C") ? !Objects.equals(clients[i],marks[i]) : marks[i]!=null)) conflict=true;
        }
        return report.append(conflict?"Inconclusif ou contradictoire.":
            mode.equals("C")?"Calibration complète. Conserver ce rapport.":
            "Marqueurs A seuls. Comparer à une calibration complète sur le même démarrage.").toString();
    }
}
