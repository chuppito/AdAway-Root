package fr.chuppito.lab;
public class Secondary extends android.app.Service {
    @Override public android.os.IBinder onBind(android.content.Intent i){return null;}
    @Override public void onCreate(){super.onCreate();Client.observe();}
}
