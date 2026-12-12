package fr.chuppito.adawayroot;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.net.*;
import android.os.*;
import android.text.TextWatcher;
import android.text.Editable;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.*;

/** Local eligibility checks only. No shell is requested until the explicit compatibility action. */
public final class ExclusionsActivity extends Activity {
    private static final int NAVY=0xff103348, TEAL=0xff006b61;
    private static final String NONE="Exclusion système indisponible · aucun module de routage vérifié";
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final List<Entry> all=new ArrayList<>(), shown=new ArrayList<>();
    private final List<String> journal=new ArrayList<>();
    private final Set<String> selected=new TreeSet<>();
    private final Rows rows=new Rows();
    private SharedPreferences prefs;
    private PackageManager pm;
    private ConnectivityManager cm;
    private TextView status,count;
    private CheckBox only;
    private EditText search;
    private Button toggle,compat;
    private boolean running;
    private int generation;
    private String pending,details="Accès root non testé";
    private final ConnectivityManager.NetworkCallback observer=new ConnectivityManager.NetworkCallback(){
        @Override public void onAvailable(Network n){network("Réseau par défaut "+n);}
        @Override public void onLost(Network n){network("Réseau perdu "+n);}
    };
    private void network(String line){
        runOnUiThread(()->{
            if(!running||isDestroyed())return;
            log(line);
            inventory();
        });
    }
    private int dp(int size){return Math.round(size*getResources().getDisplayMetrics().density);}
    private TextView label(String value,int sp,int color){
        TextView t=new TextView(this);
        t.setText(value);t.setTextColor(color);t.setTextSize(sp);
        t.setPadding(0,dp(3),0,dp(3));return t;
    }
    private Button action(String title,View.OnClickListener listener){
        Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextSize(13);
        b.setOnClickListener(listener);return b;
    }
    private void log(String line){
        journal.add(DateFormat.getTimeInstance().format(new Date())+" · "+line);
        if(journal.size()>100)journal.remove(0);
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("root_choices",MODE_PRIVATE);
        selected.addAll(prefs.getStringSet("wanted",Collections.emptySet()));
        pm=getPackageManager();cm=getSystemService(ConnectivityManager.class);
        if(state!=null){
            pending=state.getString("pending");
            details=state.getString("details",details);
            journal.addAll(state.getStringArrayList("journal"));
        }
        getWindow().setStatusBarColor(NAVY);
        LinearLayout page=new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(0xfff5f9fa);
        page.setPadding(dp(14),dp(10),dp(14),dp(6));
        setContentView(page);
        ListView list=new ListView(this);
        LinearLayout head=new LinearLayout(this);head.setOrientation(LinearLayout.VERTICAL);
        TextView title=label("Exclusions ROOT",27,NAVY);title.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(title);
        head.addView(label(NONE,15,0xff983d17));
        head.addView(label("Les cases mémorisent vos choix. Le prototype vérifie les UID et le réseau pendant que cet écran reste ouvert. Il ne modifie aucun trafic.",14,NAVY));
        status=label("",14,TEAL);head.addView(status);
        toggle=action("Activer le prototype de vérification",v->{
            if(running)stopChecks();
            else {
                try{
                    cm.registerDefaultNetworkCallback(observer);
                    running=true;
                    log("Vérification locale activée. Aucune exclusion appliquée.");
                    inventory();
                }catch(RuntimeException e){log("Surveillance indisponible · "+e.getClass().getSimpleName());}
                update();
            }
        });
        toggle.setTextColor(Color.WHITE);
        toggle.setBackgroundTintList(android.content.res.ColorStateList.valueOf(TEAL));
        head.addView(toggle,-1,-2);
        compat=action("Vérifier la compatibilité (accès root)",v->inspect());
        head.addView(compat,-1,-2);
        search=new EditText(this);search.setSingleLine();search.setTextSize(16);
        search.setHint("Rechercher par nom ou paquet");
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int p,int c,int a){}
            public void onTextChanged(CharSequence s,int p,int b,int c){}
            public void afterTextChanged(Editable s){filter();}
        });
        head.addView(search);
        only=new CheckBox(this);only.setText("Sélections uniquement");
        only.setOnCheckedChangeListener((v,b)->filter());head.addView(only);
        count=label("Chargement…",14,NAVY);head.addView(count);
        list.addHeaderView(head,null,false);list.setAdapter(rows);
        page.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout actions=new LinearLayout(this);
        actions.addView(action("Journal technique",v->display()),new LinearLayout.LayoutParams(0,-2,1));
        actions.addView(action("Exporter",v->export()),new LinearLayout.LayoutParams(0,-2,1));
        actions.addView(action("Retour",v->finish()));
        page.addView(actions,-1,-2);
        log("Session ouverte · prototype désactivé");
        update();
    }
    private void update(){
        toggle.setText(running?"Désactiver le prototype de vérification":"Activer le prototype de vérification");
        status.setText((running?"Vérification active · réseau "+cm.getActiveNetwork():"Prototype désactivé")+
                "\n"+selected.size()+" sélection(s) · 0 exclusion vérifiée");
    }
    private void stopChecks(){
        if(running){
            running=false;
            cm.unregisterNetworkCallback(observer);
            log("Vérification désactivée");
            update();
        }
    }
    @Override protected void onResume(){super.onResume();inventory();}
    @Override protected void onStop(){stopChecks();super.onStop();}
    @Override protected void onDestroy(){io.shutdownNow();super.onDestroy();}
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putString("pending",pending);b.putString("details",details);
        b.putStringArrayList("journal",new ArrayList<>(journal));
    }
    private static final class Entry {
        final ApplicationInfo info;
        final String name,pkg;
        final boolean shared;
        Entry(ApplicationInfo i,String n,boolean s){info=i;pkg=i.packageName;name=n;shared=s;}
    }
    private void inventory(){
        int ticket=++generation;
        io.execute(()->{
            List<Entry> result=new ArrayList<>();
            try{
                List<ApplicationInfo> apps=pm.getInstalledApplications(0);
                Map<Integer,Integer> counts=new HashMap<>();
                for(ApplicationInfo i:apps)counts.merge(i.uid,1,Integer::sum);
                for(ApplicationInfo i:apps){
                    if(Thread.interrupted())return;
                    if(!i.packageName.equals(getPackageName()))
                        result.add(new Entry(i,i.loadLabel(pm).toString(),counts.get(i.uid)>1));
                }
                result.sort(Comparator.comparing(e->e.name,String.CASE_INSENSITIVE_ORDER));
            }catch(RuntimeException e){
                runOnUiThread(()->{if(!isDestroyed()){stopChecks();count.setText("Inventaire indisponible");log("Échec lecture des paquets");}});
                return;
            }
            runOnUiThread(()->{
                if(isDestroyed()||generation!=ticket)return;
                all.clear();all.addAll(result);
                for(String p:selected)if(all.stream().noneMatch(e->e.pkg.equals(p)))all.add(new EntryPlaceholder(p).entry);
                if(running)log("Inventaire actualisé · "+result.size()+" paquets visibles · "+selected.size()+" choix");
                filter();
            });
        });
    }
    private static final class EntryPlaceholder {
        final Entry entry;
        EntryPlaceholder(String pkg){
            ApplicationInfo i=new ApplicationInfo();i.packageName=pkg;i.uid=-1;
            entry=new Entry(i,"Paquet absent ou invisible",false);
        }
    }
    private void filter(){
        String q=search.getText().toString().toLowerCase(Locale.ROOT).trim();
        shown.clear();
        for(Entry e:all)if((!only.isChecked()||selected.contains(e.pkg))&&
                (e.name+" "+e.pkg).toLowerCase(Locale.ROOT).contains(q))shown.add(e);
        count.setText(shown.isEmpty()?"Aucun résultat":shown.size()+" résultat(s) · profil actuel");
        rows.notifyDataSetChanged();update();
    }
    private String state(Entry e){
        if(e.info.uid<0)return "Indisponible";
        return "UID "+e.info.uid+(e.shared?" partagé · attribution refusée":"")+
                (selected.contains(e.pkg)?" · sélectionnée, non appliquée":"");
    }
    private final class Rows extends BaseAdapter {
        public int getCount(){return shown.size();}
        public Entry getItem(int i){return shown.get(i);}
        public long getItemId(int i){return i;}
        public View getView(int i,View unused,ViewGroup parent){
            Entry e=getItem(i);
            LinearLayout row=new LinearLayout(ExclusionsActivity.this);
            row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(8),0,dp(8));
            ImageView icon=new ImageView(ExclusionsActivity.this);
            icon.setImageDrawable(e.info.uid<0?pm.getDefaultActivityIcon():e.info.loadIcon(pm));
            row.addView(icon,dp(38),dp(38));
            LinearLayout text=new LinearLayout(ExclusionsActivity.this);
            text.setOrientation(LinearLayout.VERTICAL);text.setPadding(dp(10),0,0,0);
            TextView title=label(e.name,16,NAVY);title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setMaxLines(2);text.addView(title);
            text.addView(label(e.pkg,13,NAVY));text.addView(label(state(e),12,TEAL));
            row.addView(text,new LinearLayout.LayoutParams(0,-2,1));
            CheckBox box=new CheckBox(ExclusionsActivity.this);
            box.setContentDescription(e.pkg);box.setChecked(selected.contains(e.pkg));
            box.setOnCheckedChangeListener((v,checked)->{
                if(checked)selected.add(e.pkg);else selected.remove(e.pkg);
                prefs.edit().putStringSet("wanted",new HashSet<>(selected)).apply();
                log((checked?"Sélection · ":"Retrait · ")+e.pkg+" · "+state(e));filter();
            });
            row.addView(box);row.setOnClickListener(v->box.toggle());return row;
        }
    }
    private void inspect(){
        compat.setEnabled(false);compat.setText("Vérification en cours…");
        io.execute(()->{
            String result;
            try{result=RootCheck.inspect(Collections.emptySet());}
            catch(Exception|LinkageError e){result="Indisponible · "+e;}
            String output=result;
            runOnUiThread(()->{
                if(isDestroyed())return;
                details=output;log("Contrôle de compatibilité · "+NONE);
                compat.setEnabled(true);compat.setText("Vérifier la compatibilité (accès root)");
                if(!isFinishing()&&hasWindowFocus())display();
            });
        });
    }
    private String report(){
        StringBuilder s=new StringBuilder("AdAway Root "+BuildConfig.VERSION_NAME+" · "+new Date()+
                "\nAndroid "+Build.VERSION.SDK_INT+" · "+Build.SUPPORTED_ABIS[0]+"\n"+NONE+"\n"+status.getText()+
                "\nZygisk par processus et politique de démontage non confirmés\n"+details+"\n\nChoix locaux\n");
        for(Entry e:all)if(selected.contains(e.pkg))s.append(e.pkg).append(" · ").append(state(e)).append('\n');
        return s+"\nJournal de session\n"+String.join("\n",journal);
    }
    private void display(){
        TextView t=label(report(),14,NAVY);t.setTextIsSelectable(true);t.setPadding(dp(18),dp(10),dp(18),dp(12));
        ScrollView scroll=new ScrollView(this);scroll.addView(t);
        new AlertDialog.Builder(this).setTitle("Journal technique").setView(scroll).setPositiveButton("Fermer",null)
                .setNeutralButton("Copier",(d,w)->getSystemService(ClipboardManager.class)
                        .setPrimaryClip(ClipData.newPlainText("Exclusions ROOT",t.getText()))).show();
    }
    private void export(){
        pending=report();
        try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/plain").putExtra(Intent.EXTRA_TITLE,"AdAway-Root-exclusions.txt"),12);}
        catch(ActivityNotFoundException e){Toast.makeText(this,"Sélecteur indisponible",Toast.LENGTH_SHORT).show();}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=12||result!=RESULT_OK||data==null||data.getData()==null||pending==null)return;
        String snapshot=pending;pending=null;
        io.execute(()->{
            String message="Rapport exporté";
            try(OutputStream s=getContentResolver().openOutputStream(data.getData(),"wt")){
                if(s==null)throw new IOException();
                s.write(snapshot.getBytes(StandardCharsets.UTF_8));
            }catch(Exception e){message="Échec de l’export";}
            String outcome=message;
            runOnUiThread(()->Toast.makeText(this,outcome,Toast.LENGTH_SHORT).show());
        });
    }
}
