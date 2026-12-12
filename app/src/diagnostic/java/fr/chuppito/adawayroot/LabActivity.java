package fr.chuppito.adawayroot;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import android.widget.*;
import com.topjohnwu.superuser.Shell;
import java.io.*;
import java.util.*;
import java.security.MessageDigest;
import java.util.concurrent.*;

public final class LabActivity extends Activity {
    private static final String[] PACKAGES={"fr.chuppito.lab.first","fr.chuppito.lab.second"};
    private static final String[] HASH={
        "a3f6099b6d262ab640d37fb62406db9a04c63fd23e31b4cfac68bc9739dc2255",
        "588306e9f1654c10491585ac5dbce63b8735651689aab7b9f8af1ebceb97e89d"};
    private static final String CHECK=
        "test \"$(id -u)\" = 0 || exit 1\n"+
        "cd /data/adb/modules/adaway_lab_presence || exit 2\n"+
        "grep -qx 'id=adaway_lab_presence' module.prop && grep -Fxq 'version=0.1.0-alpha.4' module.prop && "+
        "test \"$(sha256sum zygisk/arm64-v8a.so | cut -d' ' -f1)\" = d475fb1c43da29ce8ce9bec3e1f3d45362bed4f6611e3a42a3dbd5b883f57d1c || exit 3\n"+
        "test ! -e disable && test ! -e remove && test -f session && test ! -L session || exit 4\n"+
        "head -c 25 session && logcat -d -b main -v epoch -t 3000 -s AwrLab4:I LabDNS:I";
    final ExecutorService executor=Executors.newSingleThreadExecutor();
    TextView output;
    boolean busy;
    void button(LinearLayout layout,String title,Runnable run){
        Button b=new Button(this);
        b.setText(title); b.setAllCaps(false);
        b.setOnClickListener(v->{if(!busy)run.run();});
        layout.addView(b);
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32,64,32,64);
        scroll.addView(layout);
        TextView title=new TextView(this);
        title.setTextSize(18);
        title.setText("Laboratoire Zygisk · α4\nAucune exclusion DNS. Installation et activation externes soumises à validation.\nAprès arrêt forcé des deux témoins et Action dans KernelSU, lancer A puis B avec Retour entre les deux.");
        layout.addView(title);
        button(layout,"Ouvrir A",()->runLab(0));
        button(layout,"Ouvrir B",()->runLab(1));
        button(layout,"Lire la session avec libsu",()->runLab(-1));
        output=new TextView(this);
        output.setTextIsSelectable(true);
        output.setTextSize(16);
        output.setText("Aucune lecture effectuée.");
        layout.addView(output);
        button(layout,"Copier le rapport",()->getSystemService(ClipboardManager.class)
            .setPrimaryClip(ClipData.newPlainText("Zygisk",output.getText())));
        button(layout,"Exporter le rapport",()->startActivity(Intent.createChooser(
            new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,output.getText().toString()),"Rapport")));
        button(layout,"Retour",this::finish);
        setContentView(scroll);
    }
    int verify(int i)throws Exception{
        PackageManager pm=getPackageManager();
        ApplicationInfo app=pm.getApplicationInfo(PACKAGES[i],0);
        String[] names=pm.getPackagesForUid(app.uid);
        if(app.uid<10000 || app.uid>19999 || names==null || names.length!=1 ||
            !PACKAGES[i].equals(names[0]) || app.splitSourceDirs!=null)
            throw new IOException("UID ou APK incompatible");
        MessageDigest digest=MessageDigest.getInstance("SHA-256");
        try(InputStream in=new FileInputStream(app.sourceDir)){
            byte[] buf=new byte[32768];
            for(int n;(n=in.read(buf))>0;) digest.update(buf,0,n);
        }
        StringBuilder hex=new StringBuilder();
        for(byte b:digest.digest()) hex.append(String.format(Locale.ROOT,"%02x",b&255));
        if(!HASH[i].contentEquals(hex)) throw new IOException("Empreinte APK inattendue");
        return app.uid;
    }
    String read(int a,int b)throws Exception{
        try(Shell shell=Shell.Builder.create().setTimeout(15).build()){
            if(!shell.isRoot())return "Root indisponible.";
            List<String> lines=new ArrayList<>();
            // A subshell keeps exits local to this job.
            int result=shell.newJob().add("(\n"+CHECK+"\n)").to(lines).exec().getCode();
            switch(result){
                case 2:return "Module introuvable.";
                case 3:return "Version ou bibliothèque incompatible.";
                case 4:return "Module désactivé ou sans session.";
                case 0:return Presence.evaluate(lines,a,b,System.currentTimeMillis()/1000,SystemClock.elapsedRealtime()/1000);
                default:return "Lecture impossible ("+result+").";
            }
        }
    }
    void runLab(int index){
        busy=true;
        output.setText("Vérification…");
        executor.execute(()->{
            String report="Présence α4 · aucune exclusion DNS\n";
            boolean launch=false;
            try{
                int a=verify(0),b=verify(1);
                if(a==b)throw new IOException("UID partagé");
                report+="APK vérifiés · A "+a+" · B "+b+"\n";
                if(index<0) report+=read(a,b);
                else launch=true;
            }catch(Exception e){report+="Contrôle interrompu · "+e.getClass().getSimpleName()+" "+e.getMessage();}
            final String text=report;
            final boolean open=launch;
            runOnUiThread(()->{
                busy=false;
                if(isDestroyed() || isFinishing())return;
                output.setText(text);
                if(open)try{startActivity(new Intent().setClassName(PACKAGES[index],"fr.chuppito.lab.Client"));}
                catch(RuntimeException e){output.append("Lancement impossible.");}
            });
        });
    }
    @Override protected void onDestroy(){executor.shutdownNow();super.onDestroy();}
}
