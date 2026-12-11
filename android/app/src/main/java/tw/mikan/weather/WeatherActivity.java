package tw.mikan.weather;

import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import org.json.*;

public final class WeatherActivity extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    static final String PICK_CITY="tw.mikan.weather.PICK_CITY";
    private static final int LOCATION_PERMISSION = 41;
    private final Handler locationHandler = new Handler(Looper.getMainLooper());
    private final Runnable locationTimeout = () -> {
        stopLocating();
        showLocationMessage("定位逾時，請手動選擇城市。");
    };
    private LocationListener locationListener;
    private LinearLayout page;
    private ScrollView scroll;
    private final int ink=Color.rgb(41,62,48),muted=Color.rgb(88,107,91),cream=Color.rgb(248,249,243);

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(cream);
        getWindow().setNavigationBarColor(cream);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        scroll=new ScrollView(this);
        scroll.setBackgroundColor(cream);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(0,insets.getSystemWindowInsetTop(),0,insets.getSystemWindowInsetBottom());
            return insets;
        });
        page=new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20),dp(14),dp(20),dp(24));
        scroll.addView(page);setContentView(scroll);
        handle(getIntent());
    }
    @Override public void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handle(intent);}
    void handle(Intent intent){if(PICK_CITY.equals(intent.getAction())){intent.setAction(null);cities();}}
    @Override public void onStart(){super.onStart();Store.prefs(this).registerOnSharedPreferenceChangeListener(this);render();WeatherJob.request(this,false);}
    @Override public void onStop(){stopLocating();Store.prefs(this).unregisterOnSharedPreferenceChangeListener(this);super.onStop();}
    @Override public void onSharedPreferenceChanged(SharedPreferences p,String key){render();}
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView text(String label,int size,boolean bold,int color){
        TextView v=new TextView(this);
        v.setText(label);v.setTextSize(size);v.setTextColor(color);
        if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return v;
    }
    GradientDrawable background(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    void gap(int n){page.addView(new Space(this),new LinearLayout.LayoutParams(1,dp(n)));}
    void section(String title){gap(17);page.addView(text(title,18,true,ink));gap(6);}
    LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);page.addView(r);return r;}
    void button(LinearLayout row,String title,Runnable action,boolean primary){
        Button b=new Button(this);
        b.setText(title);b.setTextSize(14);b.setTextColor(primary?Color.WHITE:ink);b.setAllCaps(false);
        b.setBackground(background(primary?Color.rgb(78,114,86):Color.rgb(231,237,224),11));
        b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(44),1);
        if(row.getChildCount()>0)lp.leftMargin=dp(8);
        row.addView(b,lp);
    }
    void line(String left,String right){
        LinearLayout r=row();r.setPadding(0,dp(6),0,dp(6));
        r.addView(text(left,14,false,muted),new LinearLayout.LayoutParams(0,-2,1));
        r.addView(text(right,14,true,ink));
    }
    void cities(){
        stopLocating();
        new AlertDialog.Builder(this).setTitle("桌面小工具的城市")
            .setSingleChoiceItems(Forecast.NAMES,Store.city(this),(dialog,index)->{
                Store.prefs(this).edit().putInt("city",index).apply();
                CatWidget.drawAll(this);WeatherJob.request(this,false);dialog.dismiss();
            }).setNegativeButton("取消",null).show();
    }
    private void locateCity() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, LOCATION_PERMISSION);
            return;
        }
        LocationManager manager = getSystemService(LocationManager.class);
        if (manager == null || !manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            showLocationMessage("請開啟 GPS，或手動選擇城市。");
            return;
        }
        stopLocating();
        locationListener = new LocationListener() {
            @Override public void onLocationChanged(Location location) {
                if (locationListener != this) return;
                stopLocating();
                int nearest = 0;
                float shortest = Float.MAX_VALUE;
                float[] result = new float[1];
                for (int city = 0; city < Forecast.NAMES.length; city++) {
                    Location.distanceBetween(location.getLatitude(), location.getLongitude(),
                            Double.parseDouble(Forecast.LAT[city]), Double.parseDouble(Forecast.LON[city]), result);
                    if (result[0] < shortest) {
                        shortest = result[0];
                        nearest = city;
                    }
                }
                if (shortest > 100_000) {
                    showLocationMessage("附近沒有支援的城市，請手動選擇。");
                    return;
                }
                Store.prefs(WeatherActivity.this).edit().putInt("city", nearest).apply();
                CatWidget.drawAll(WeatherActivity.this);
                WeatherJob.request(WeatherActivity.this, false);
                showLocationMessage("最近的預報城市為 " + Forecast.NAMES[nearest]);
            }

            @Override public void onProviderDisabled(String provider) {
                if (locationListener != this) return;
                stopLocating();
                showLocationMessage("GPS 已關閉，請手動選擇城市。");
            }

            @Override public void onProviderEnabled(String provider) {}
            @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
        };
        try {
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f,
                    locationListener, Looper.getMainLooper());
            locationHandler.postDelayed(locationTimeout, 20_000L);
            showLocationMessage("正在搜尋最近的預報城市…");
        } catch (SecurityException | IllegalArgumentException ex) {
            stopLocating();
            showLocationMessage("無法取得 GPS 定位，請手動選擇城市。");
        }
    }

    private void stopLocating() {
        locationHandler.removeCallbacks(locationTimeout);
        LocationListener listener = locationListener;
        locationListener = null;
        LocationManager manager = getSystemService(LocationManager.class);
        if (listener != null && manager != null) manager.removeUpdates(listener);
    }

    private void showLocationMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode != LOCATION_PERMISSION) return;
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            locateCity();
        } else {
            showLocationMessage("未授權精確定位，可手動選擇城市。");
        }
    }

    void themes(){
        String[] items={"依月份自動換季","春櫻花園","盛夏海岸","秋楓林間","冬日草原"};
        new AlertDialog.Builder(this).setTitle("季節佈景").setSingleChoiceItems(items,
            Store.prefs(this).getInt("season",-1)+1,(dialog,index)->{
                Store.prefs(this).edit().putInt("season",index-1).apply();CatWidget.drawAll(this);dialog.dismiss();
            }).setNegativeButton("取消",null).show();
    }
    void sources(){
        new AlertDialog.Builder(this).setTitle("優先氣象來源").setSingleChoiceItems(Forecast.SOURCES,
            Store.preferred(this).equals(Forecast.OPEN)?0:1,(dialog,index)->{
                Store.prefs(this).edit().putString("source",Forecast.SOURCES[index]).apply();
                CatWidget.drawAll(this);dialog.dismiss();
            }).setNegativeButton("取消",null).show();
    }
    void pin(){
        AppWidgetManager m=AppWidgetManager.getInstance(this);
        if(m.isRequestPinAppWidgetSupported()&&m.requestPinAppWidget(new ComponentName(this,CatWidget.class),null,null))return;
        new AlertDialog.Builder(this).setTitle("加入橘貓天氣")
            .setMessage("長按手機桌面的空白處，打開「小工具」，找到「橘日氣象」，再把「橘貓天氣」拖到桌面。")
            .setPositiveButton("知道了",null).show();
    }
    private void render(){
        if(page==null)return;
        int city=Store.city(this);
        String source=Store.chosen(this,city);
        JSONObject f=Store.get(this,city,source);
        page.removeAllViews();page.addView(text("橘日氣象",26,true,ink));gap(12);
        View preview=CatWidget.views(this,-1,false).apply(this,page);
        preview.findViewById(R.id.city).setOnClickListener(v->cities());
        preview.findViewById(R.id.cat).setOnClickListener(v->{
            TextView tag=preview.findViewById(R.id.season);
            CharSequence previous=tag.getText();tag.setText("♥ 呼嚕～");
            tag.postDelayed(()->tag.setText(previous),1400);
        });
        preview.findViewById(R.id.card).setOnClickListener(null);
        preview.findViewById(R.id.details).setOnClickListener(v->sources());
        page.addView(preview,new LinearLayout.LayoutParams(-1,dp(172)));
        gap(12);
        LinearLayout primary=row();button(primary,"加入主畫面",this::pin,true);button(primary,"選擇城市",this::cities,false);
        LinearLayout location = row();
        button(location, "GPS 選擇最近的預報城市", this::locateCity, false);
        section("逐時預報");
        JSONArray hours=f.optJSONArray("hours");
        if(hours==null){page.addView(text("連上網路後會自動取得預報。",14,false,muted));}
        else{
            HorizontalScrollView strip=new HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);
            LinearLayout tiles=new LinearLayout(this);
            for(int i=0;i<hours.length();i++){
                JSONObject h=hours.optJSONObject(i);if(h==null)continue;
                String t=h.optString("time");if(t.length()<16)continue;
                TextView tile=text(t.substring(11,16)+"\n"+Store.degree(h,"temp")+"\n"+Forecast.description(h.optInt("code",-1)),13,false,ink);
                tile.setGravity(Gravity.CENTER);tile.setPadding(dp(7),dp(8),dp(7),dp(8));
                tile.setBackground(background(i==0?Color.rgb(255,237,218):Color.WHITE,12));
                LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(dp(85),-2);params.rightMargin=dp(5);
                tiles.addView(tile,params);
            }
            strip.addView(tiles);page.addView(strip);
        }
        JSONArray days=f.optJSONArray("days");
        if(days!=null){
            section("七日預報");
            for(int i=0;i<days.length();i++){
                JSONObject d=days.optJSONObject(i);if(d==null)continue;
                String date=d.optString("date");
                line((date.length()==10?date.substring(5).replace('-','/'):date)+"   "+Forecast.description(d.optInt("code",-1)),Store.degree(d,"lo")+" — "+Store.degree(d,"hi"));
            }
        }
        section("氣象來源");
        for(String name:Forecast.SOURCES){
            JSONObject info=Store.get(this,city,name);
            line(name,info.has("temp")?Store.degree(info,"temp")+" · "+(Store.fresh(info)?"已更新":"快取"):info.optBoolean("failed")?"暫無資料":"等待更新");
        }
        LinearLayout controls=row();button(controls,"優先來源",this::sources,false);
        button(controls,"重新整理",()->{WeatherJob.request(this,true);Toast.makeText(this,"已排定更新，連網後取得預報",Toast.LENGTH_SHORT).show();},false);
        section("場景設定");
        LinearLayout choices=row();button(choices,"季節佈景",this::themes,false);
        boolean enabled=Store.prefs(this).getBoolean("festival",true);
        button(choices,"農曆節慶 · "+(enabled?"開":"關"),()->{
            Store.prefs(this).edit().putBoolean("festival",!enabled).apply();CatWidget.drawAll(this);
        },false);
    }
}
