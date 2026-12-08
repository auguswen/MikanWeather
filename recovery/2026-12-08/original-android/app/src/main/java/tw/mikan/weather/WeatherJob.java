package tw.mikan.weather;

import android.app.job.*;
import android.content.*;
import android.os.PersistableBundle;
import android.os.Handler;
import android.os.Looper;
import java.util.HashMap;
import java.util.concurrent.*;
import org.json.*;

public final class WeatherJob extends JobService {
    private final ExecutorService pool=Executors.newCachedThreadPool();
    private final HashMap<Integer,Future<?>> running=new HashMap<>();
    private final Handler main=new Handler(Looper.getMainLooper());

    static void request(Context c,boolean force){
        int city=Store.city(c),id=3200+city;
        if(!force&&System.currentTimeMillis()-Store.prefs(c).getLong("attempt:"+city,0)<15*60000L)return;
        JobScheduler scheduler=c.getSystemService(JobScheduler.class);
        if(scheduler==null||scheduler.getPendingJob(id)!=null)return;
        PersistableBundle extras=new PersistableBundle();
        extras.putInt("city",city);
        scheduler.schedule(new JobInfo.Builder(id,new ComponentName(c,WeatherJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setMinimumLatency(0).setExtras(extras).build());
    }
    @Override public boolean onStartJob(JobParameters params){
        final int city=params.getExtras().getInt("city");
        Future<?> task=pool.submit(()->{
            boolean any=false;
            for(String source:Forecast.SOURCES){
                JSONObject data;
                try{
                    data=Forecast.fetch(source,city);
                    data.put("fetched",System.currentTimeMillis());
                    any=true;
                }catch(Exception e){
                    data=Store.get(this,city,source);
                    try{data.put("failed",true);}catch(JSONException ignored){}
                }
                if(Thread.currentThread().isInterrupted())return;
                Store.prefs(this).edit().putString(Store.key(city,source),data.toString()).apply();
                CatWidget.drawAll(this);
            }
            if(Thread.currentThread().isInterrupted())return;
            Store.prefs(this).edit().putLong("attempt:"+city,System.currentTimeMillis()).apply();
            final boolean retry=!any;
            main.post(()->{running.remove(params.getJobId());jobFinished(params,retry);});
        });
        running.put(params.getJobId(),task);
        return true;
    }
    @Override public boolean onStopJob(JobParameters params){
        Future<?> task=running.remove(params.getJobId());
        if(task!=null)task.cancel(true);
        return true;
    }
    @Override public void onDestroy(){pool.shutdownNow();super.onDestroy();}
}
