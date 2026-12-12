package fr.chuppito.adawayroot;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public final class DiagnosticActivity extends Activity {
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    TextView report,status;
    EditText domain;
    Button start,copy,export,check,compare;
    CheckBox root;
    Future<?> task;
    String pending;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView text(LinearLayout panel,String value,int size,int color){
        TextView t=new TextView(this);
        t.setText(value);t.setTextSize(size);t.setTextColor(color);
        t.setPadding(0,dp(6),0,dp(6)); t.setLineSpacing(0,1.14f);
        panel.addView(t,-1,-2);return t;
    }
    Button button(LinearLayout panel,String title,View.OnClickListener action){
        Button b=new Button(this);
        b.setText(title);b.setAllCaps(false);b.setOnClickListener(action);
        panel.addView(b,-1,-2);return b;
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        int navy=0xff103348,teal=0xff006b61;
        getWindow().setStatusBarColor(navy);
        ScrollView scroll=new ScrollView(this);
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20),dp(18),dp(20),dp(32));
        panel.setBackgroundColor(0xfff5f9fa);
        scroll.addView(panel);setContentView(scroll);
        text(panel,"ADAWAY ROOT   /   "+BuildConfig.VERSION_NAME,13,teal).setTypeface(Typeface.DEFAULT_BOLD);
        button(panel,"Exclusions ROOT",v->startActivity(new Intent(this,ExclusionsActivity.class)));
        button(panel,"Laboratoire Zygisk",v->startActivity(new Intent(this,LabActivity.class)));
        text(panel,"Diagnostic DNS",30,navy).setTypeface(Typeface.DEFAULT_BOLD);
        text(panel,"Base AdAway "+BuildConfig.ADAWAY_BASE+" · Blocage inactif dans cette application",15,navy);
        text(panel,"Les requêtes utilisent le réseau actuel. Laissez AdAway officiel actif. Aucun réglage ne sera modifié.",15,navy);
        domain=new EditText(this);
        domain.setHint("Domaine supplémentaire (facultatif)");
        domain.setSingleLine();domain.setTextSize(15);
        domain.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        panel.addView(domain,-1,-2);
        root=new CheckBox(this);
        root.setText("Lire aussi le fichier hosts de netd (accès root)");
        panel.addView(root);
        check=button(panel,"Vérifier les droits root et la compatibilité",v->launch(1));
        start=button(panel,"Lancer le diagnostic complet",v->launch(0));
        start.setBackgroundTintList(android.content.res.ColorStateList.valueOf(teal));
        start.setTextColor(Color.WHITE);
        status=text(panel,"5 domaines · 55 mesures · IPv4 et IPv6",15,teal);
        text(panel,"Exclusion système désactivée · aucun module chargé par cette application. Test volontaire entre deux processus avec connexion TLS à d.applovin.com, sans requête HTTP.",14,navy);
        compare=button(panel,"Comparer les témoins DNS et TLS",v->launch(2));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        copy=button(panel,"Copier le rapport complet",v->{
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Diagnostic DNS",report.getText().toString()));
            toast("Rapport copié");
        });
        export=button(panel,"Exporter le rapport",v->{
            pending=report.getText().toString();
            try {startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("text/plain").putExtra(Intent.EXTRA_TITLE,"AdAway-Root-DNS.txt"),7);}
            catch(ActivityNotFoundException e){toast("Aucun sélecteur de fichiers disponible");}
        });
        text(panel,"Le rapport contient les domaines, les IP et les DNS du réseau. Vérifiez-le avant de le partager.",13,navy);
        report=text(panel,"",14,navy);
        report.setTextIsSelectable(true);
        if(saved!=null){
            domain.setText(saved.getString("domain",""));root.setChecked(saved.getBoolean("root"));
            report.setText(saved.getString("report",""));pending=saved.getString("pending");
            status.setText(saved.getString("status"));
        }
        ready();
    }
    void ready(){
        start.setEnabled(true);domain.setEnabled(true);root.setEnabled(true);
        check.setEnabled(true);compare.setEnabled(true);
        copy.setEnabled(report.length()>0);export.setEnabled(report.length()>0);
    }
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    void launch(int action){
        String s=action==0?domain.getText().toString().trim():"";
        String extra;
        try{extra=s.isEmpty()?"":Probe.domain(s);}
        catch(IllegalArgumentException e){domain.setError("Saisissez un nom comme example.org, sans URL");return;}
        boolean withRoot=root.isChecked();
        start.setEnabled(false);copy.setEnabled(false);export.setEnabled(false);
        domain.setEnabled(false);root.setEnabled(false);
        check.setEnabled(false);compare.setEnabled(false);
        if(report.length()>100000)report.setText("");
        report.append("\nAdAway Root "+BuildConfig.VERSION_NAME+" · "+new java.util.Date()+
                "\nExclusion système désactivée · aucun relais · chargement Zygisk par processus non vérifié\n");
        status.setText(action==1?"Vérification root…":action==2?"Comparaison DNS et TLS…":"Lecture des fichiers hosts…");
        task=worker.submit(()->{
            String result="Diagnostic terminé";
            try{
                java.util.function.Consumer<String> log=line->runOnUiThread(()->{
                    if(isDestroyed()) return;
                    if(line.startsWith("\n◆ "))status.setText("Test de "+line.substring(3));
                    report.append(line+"\n\n");
                });
                if(action==1) log.accept(RootCheck.inspect(java.util.Collections.emptySet()));
                else if(action==2)new Comparison(getApplicationContext(),log).run(withRoot);
                else new Probe(getApplicationContext(),log).run(extra,withRoot);
            }catch(Exception|LinkageError e){result="Interrompu · "+e;}
            String end=result;
            runOnUiThread(()->{if(!isDestroyed()){status.setText(end);report.append(end+"\n");ready();}});
        });
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putString("domain",domain.getText().toString());out.putBoolean("root",root.isChecked());
        out.putString("report",report.getText().toString());out.putString("pending",pending);
        out.putString("status",task!=null&&!task.isDone()?"Rapport partiel · relancer le diagnostic":status.getText().toString());
    }
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=7||result!=RESULT_OK||data==null||pending==null)return;
        Uri uri=data.getData(); if(uri==null)return;
        String snapshot=pending;pending=null;
        worker.execute(()->{
            try{
                try(OutputStream stream=getContentResolver().openOutputStream(uri,"wt")){
                    if(stream==null)throw new IOException();
                    stream.write(snapshot.getBytes(StandardCharsets.UTF_8));
                }
                runOnUiThread(()->toast("Rapport exporté"));
            }catch(Exception e){runOnUiThread(()->toast("Export impossible"));}
        });
    }
}
