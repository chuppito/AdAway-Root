package fr.chuppito.adawayroot;
import java.util.*;

public class PresenceTest {
    static void check(String mode,int mask,long age,boolean ok) {
        List<String> lines=new ArrayList<>();
        lines.add(mode+" 10235 10236 1797104190");
        for(int i=0;i<4;i++){
            int uid=i<2?10235:10236,pid=3100+i;
            String prefix="1797104194.288  "+pid+"  3207 I ";
            lines.add(prefix+"LabDNS  : fr.chuppito.lab."+(i<2?"first":"second")+
                (i%2==0?"":":worker")+" UID="+uid+" PID="+pid+" round=0 Java=[]");
            if((mask&(1<<i))!=0)lines.add(prefix+"AwrLab4 : v4 1797104190 "+mode+
                (i<2?" A":" B")+(i%2==0?" M ":" W ")+uid+" "+pid);
        }
        String result=Presence.evaluate(lines,10235,10236,1797104190+age,800);
        if((result.contains("complète") && !result.contains("Inconclusif"))!=ok)
            throw new AssertionError(result);
        if(ok) {
            for(int i=1;i<lines.size();i++){
                List<String> copy=new ArrayList<>(lines);
                copy.set(i,copy.get(i).replace("  3","  9"));
                if(Presence.evaluate(copy,10235,10236,1797104190+age,800).contains("complète"))
                    throw new AssertionError("Wrong PID");
            }
        }
    }
    public static void main(String[] args) {
        for(int mask=0;mask<16;mask++){
            check("C",mask,10,mask==15);
            check("S",mask,10,mask==3);
        }
        check("C",15,600,false);
        check("S",3,-1,false);
        System.out.println("PASS session correlation");
    }
}
