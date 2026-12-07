package ru.dargosplit.collector;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int BG=Color.rgb(13,17,23), PANEL=Color.rgb(25,31,40), TEXT=Color.rgb(235,240,247), MUTED=Color.rgb(145,158,175), ACCENT=Color.rgb(0,190,170), WARN=Color.rgb(245,176,65);
    private SharedPreferences prefs;
    private LinearLayout root, content, nav;
    private TextView pageTitle, connection;
    private String current="Обзор";

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs=getSharedPreferences("dsp_profile",MODE_PRIVATE);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG);
        LinearLayout header=new LinearLayout(this); header.setPadding(dp(18),dp(14),dp(18),dp(10)); header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout brand=new LinearLayout(this); brand.setOrientation(LinearLayout.VERTICAL);
        TextView logo=label("HU-DSp",24,TEXT,true); brand.addView(logo);
        TextView ver=label("DARGO SPLIT • PREVIEW 0.1.0",10,MUTED,true); brand.addView(ver);
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        connection=label("● HAL НЕ ПРОВЕРЕН",11,WARN,true); header.addView(connection);
        root.addView(header);
        pageTitle=label("Обзор",20,TEXT,true); pageTitle.setPadding(dp(18),dp(8),dp(18),dp(8)); root.addView(pageTitle);
        ScrollView scroll=new ScrollView(this); content=new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(dp(14),dp(4),dp(14),dp(18)); scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        nav=new LinearLayout(this); nav.setPadding(dp(4),dp(7),dp(4),dp(7)); nav.setBackgroundColor(PANEL);
        String[] tabs={"Обзор","Аудио","DTS / ALE","Авто","HUD","Система"};
        for(String t:tabs){ TextView v=label(t,11,MUTED,true); v.setGravity(Gravity.CENTER); v.setPadding(dp(4),dp(12),dp(4),dp(12)); nav.addView(v,new LinearLayout.LayoutParams(0,-2,1)); v.setOnClickListener(x->show(t)); }
        root.addView(nav); setContentView(root); show("Обзор"); detectHal();
    }

    private void show(String tab) {
        current=tab; pageTitle.setText(tab); content.removeAllViews();
        switch(tab){
            case "Обзор": overview(); break;
            case "Аудио": audio(); break;
            case "DTS / ALE": dts(); break;
            case "Авто": vehicle(); break;
            case "HUD": hud(); break;
            default: system(); break;
        }
        for(int i=0;i<nav.getChildCount();i++){ TextView v=(TextView)nav.getChildAt(i); boolean active=v.getText().toString().equals(tab); v.setTextColor(active?ACCENT:MUTED); }
    }

    private void overview(){
        card("HU-DSp • независимая реализация","Пробная сборка интерфейса и локального DSP-профиля. Настройки сохраняются в приложении. Запись параметров в штатный Aptiv DSP пока не активирована.");
        card("Состояние интеграции", "Aptiv Audio HAL: проверяется доступность системных интерфейсов. Команды настройки не отправляются.");
        button("ПОВТОРИТЬ ПРОВЕРКУ HAL",()->detectHal());
        card("Модули оригинального DSp","Аудио DSP • GEQ / PEQ / AutoEQ\nDTS • ALE\nOBD-II • Bluetooth\nClusterDiag / Music / Navi / Theme / Proj\nHUD • Caption Overlay • Navi Overlay");
        card("Важно для теста","Пока можно проверять навигацию, работу экранов, регулировки и сохранение профиля. Если на магнитоле отсутствует OEM API, интерфейс не сможет управлять штатными усилителем, приборной панелью или HUD.");
    }

    private void audio(){
        card("Эквалайзер GEQ","Полосы эквалайзера и предварительное усиление сохраняются как локальный профиль.");
        LinearLayout presets=new LinearLayout(this);
        String[] names={"Flat","Rock","Pop","Jazz","Custom"};
        for(String n:names){ Button b=smallButton(n); presets.addView(b,new LinearLayout.LayoutParams(0,dp(42),1)); b.setOnClickListener(v->preset(n)); }
        content.addView(presets);
        String[] bands={"31 Hz","63 Hz","125 Hz","250 Hz","500 Hz","1 kHz","2 kHz","4 kHz","8 kHz","16 kHz"};
        for(int i=0;i<bands.length;i++) slider(bands[i],"geq_"+i,-12,12,0," dB");
        slider("Preamp","preamp",-12,12,0," dB");
        card("Баланс и фейдер","Настройки баланса/фейдера профиля. Применение к штатному аудиотракту пока не подключено.");
        slider("Balance","balance",-10,10,0,"");
        slider("Fader","fader",-10,10,0,"");
        card("PEQ / AutoEQ","Параметрические фильтры, калибровочные профили и AutoEQ требуют отдельного подключения к Aptiv tuning API. На этом этапе доступна настройка GEQ-профиля.");
    }

    private void dts(){
        card("DTS Processing","Локальные флаги профиля. Они не включают обработку в штатном DSP до подключения OEM API.");
        toggle("DTS Bypass","dts_bypass",false);
        toggle("Center channel","dts_center",false);
        toggle("Phantom center","dts_phantom",false);
        toggle("TrueBass","dts_truebass",false);
        toggle("Front speaker enabled","dts_front",true);
        toggle("Rear speaker enabled","dts_rear",true);
        toggle("Subwoofer enabled","dts_sub",true);
        slider("Input gain","dts_input_gain",-12,12,0," dB");
        slider("TrueBass level","dts_truebass_level",0,100,50,"%");
        card("ALE • Auto Leveler","Настройки профиля ALE. Реальный алгоритм и параметры Aptiv будут реализованы после получения подтверждённой схемы API.");
        toggle("Auto Leveler","ale_enabled",false);
        toggle("Limiter","ale_limiter",false);
        slider("Headroom","ale_headroom",0,12,3," dB");
        slider("Smooth time","ale_smooth",0,100,50,"");
        slider("Pass-through gain","ale_gain",-12,12,0," dB");
    }

    private void vehicle(){
        card("OBD-II","Статус: адаптер не подключён. Поиск и чтение PID будут добавлены после проверки Bluetooth/BLE адаптера и протокола на автомобиле.");
        button("ПРОВЕРИТЬ BLUETOOTH",()->{
            boolean enabled=false;
            try { android.bluetooth.BluetoothAdapter a=android.bluetooth.BluetoothAdapter.getDefaultAdapter(); enabled=a!=null&&a.isEnabled(); } catch(Exception ignored){}
            toast(enabled?"Bluetooth включён":"Bluetooth недоступен или выключен");
        });
        card("Данные автомобиля","VIN / скорость / топливо / моточасы / параметры двигателя — OEM-источник не подключён. Значения не подменяются тестовыми.");
        card("Cluster integrations","ClusterDiag • ClusterMusic • ClusterNavi • ClusterProj • ClusterTheme • ClusterProjApps. Для работы нужны интерфейсы штатной приборной панели GWM.");
    }

    private void hud(){
        card("HUD","Управление штатным HUD зависит от системного сервиса GWM. Приложение пока не отправляет команды в автомобиль.");
        toggle("HUD enabled (локальный профиль)","hud_enabled",false);
        slider("HUD brightness","hud_brightness",0,100,50,"%");
        toggle("Snow theme (локальный профиль)","hud_snow",false);
        card("Overlays","Caption Overlay и Navi Overlay присутствуют в ресурсах оригинального APK. Совместимый механизм наложения и разрешения магнитолы предстоит подтвердить на устройстве.");
    }

    private void system(){
        card("Диагностика устройства","Производитель: "+Build.MANUFACTURER+"\nМодель: "+Build.MODEL+"\nУстройство: "+Build.DEVICE+"\nAndroid: "+Build.VERSION.RELEASE+" (SDK "+Build.VERSION.SDK_INT+")");
        card("Aptiv / GWM","Проверка наличия служб и каталогов выполняется без изменения системных настроек.");
        button("ПРОВЕРИТЬ HAL",()->detectHal());
        card("Профиль","Все текущие регуляторы хранятся локально в SharedPreferences. Экспорт/импорт профилей и чтение заводских калибровок будут добавлены отдельным этапом.");
        button("СБРОСИТЬ ЛОКАЛЬНЫЙ ПРОФИЛЬ",()->{ prefs.edit().clear().apply(); toast("Локальный профиль сброшен"); show(current); });
    }

    private void detectHal(){
        new Thread(()->{
            String result=""; boolean found=false;
            try {
                Process p=new ProcessBuilder("sh","-c","service list 2>/dev/null; ls -ld /vendor/aptiv /vendor/aptiv/audio 2>/dev/null").redirectErrorStream(true).start();
                ByteArrayOutputStream out=new ByteArrayOutputStream(); InputStream in=p.getInputStream(); byte[] b=new byte[2048]; int n;
                while((n=in.read(b))>0 && out.size()<300000) out.write(b,0,n);
                p.waitFor(); result=out.toString("UTF-8");
                found=result.toLowerCase(Locale.ROOT).contains("aptiv")||result.toLowerCase(Locale.ROOT).contains("audio");
            }catch(Exception e){result=e.toString();}
            final boolean f=found; final String details=result;
            runOnUiThread(()->{
                connection.setText(f?"● APTIV: СЛЕДЫ НАЙДЕНЫ":"● OEM HAL НЕ ОБНАРУЖЕН");
                connection.setTextColor(f?ACCENT:WARN);
                if(current.equals("Обзор")){ card("Результат проверки",f?"Обнаружены строки/каталоги, связанные с Aptiv. Это ещё не подтверждает доступ к API управления.":"Стандартными правами приложения интерфейс Aptiv не обнаружен. Возможны ограничения SELinux или системные права."); }
                toast(f?"Обнаружены признаки Aptiv. Нужен разбор служб.":"Aptiv HAL не найден обычными правами");
            });
        }).start();
    }

    private void slider(String title,String key,int min,int max,int def,String unit){
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(12),dp(8),dp(12),dp(6));
        LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL);
        TextView name=label(title,14,TEXT,false); row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        TextView value=label(prefs.getInt(key,def)+unit,13,ACCENT,true); row.addView(value); box.addView(row);
        SeekBar seek=new SeekBar(this); seek.setMax(max-min); seek.setProgress(prefs.getInt(key,def)-min); box.addView(seek);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean user){int v=p+min; value.setText(v+unit); if(user)prefs.edit().putInt(key,v).apply();}
            public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
        });
        content.addView(box);
    }

    private void toggle(String title,String key,boolean def){
        Switch sw=new Switch(this); sw.setText(title); sw.setTextColor(TEXT); sw.setTextSize(14); sw.setPadding(dp(12),dp(7),dp(12),dp(7));
        sw.setChecked(prefs.getBoolean(key,def)); sw.setOnCheckedChangeListener((b,v)->prefs.edit().putBoolean(key,v).apply()); content.addView(sw);
    }

    private void preset(String name){
        int[][] values={{0,0,0,0,0,0,0,0,0,0},{2,3,4,2,0,-1,2,3,4,3},{-1,0,2,4,3,0,1,2,3,2},{3,2,0,-1,2,3,1,0,2,3}};
        int idx=name.equals("Rock")?1:name.equals("Pop")?2:name.equals("Jazz")?3:0;
        SharedPreferences.Editor e=prefs.edit(); for(int i=0;i<10;i++)e.putInt("geq_"+i,values[idx][i]); e.apply(); show("Аудио"); toast("Профиль "+name+" сохранён локально");
    }

    private void card(String title,String body){
        LinearLayout c=new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(14),dp(12),dp(14),dp(12)); c.setBackground(bg(PANEL,14)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(10); content.addView(c,lp);
        TextView h=label(title,15,TEXT,true); c.addView(h); TextView b=label(body,13,MUTED,false); b.setPadding(0,dp(7),0,0); c.addView(b);
    }
    private void button(String text,Runnable action){Button b=smallButton(text); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48)); lp.bottomMargin=dp(10); content.addView(b,lp); b.setOnClickListener(v->action.run());}
    private Button smallButton(String text){Button b=new Button(this); b.setText(text); b.setTextSize(11); b.setTextColor(TEXT); b.setAllCaps(false); b.setBackground(bg(Color.rgb(34,53,62),10)); return b;}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
