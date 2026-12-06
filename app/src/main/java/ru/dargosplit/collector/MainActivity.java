package ru.dargosplit.collector;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.media.AudioDeviceInfo;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

public class MainActivity extends Activity {
    private static final int SAVE_REPORT = 4201;
    private TextView status;
    private File zipFile;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(28,28,28,28);
        TextView heading = new TextView(this);
        heading.setText("Dargo System Collector");
        heading.setTextSize(25);
        layout.addView(heading);
        TextView note = new TextView(this);
        note.setText("Сбор диагностической информации GWM / Aptiv. Только чтение: приложение не меняет настройки автомобиля и не отправляет команды в блоки управления.");
        note.setTextSize(16);
        note.setPadding(0,18,0,20);
        layout.addView(note);
        Button button = new Button(this);
        button.setText("СОБРАТЬ ОТЧЁТ");
        button.setOnClickListener(v -> collect());
        layout.addView(button);
        status = new TextView(this);
        status.setText("Нажми кнопку для создания ZIP-отчёта.");
        status.setPadding(0,20,0,0);
        layout.addView(status);
        setContentView(layout);
    }

    private void collect() {
        status.setText("Собираю сведения…");
        new Thread(() -> {
            try {
                StringBuilder info = new StringBuilder();
                info.append("DARGO SYSTEM COLLECTOR\n");
                info.append("Created: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(new Date())).append("\n\n");
                info.append("=== DEVICE ===\n")
                    .append("Manufacturer: ").append(Build.MANUFACTURER).append('\n')
                    .append("Brand: ").append(Build.BRAND).append('\n')
                    .append("Model: ").append(Build.MODEL).append('\n')
                    .append("Device: ").append(Build.DEVICE).append('\n')
                    .append("Product: ").append(Build.PRODUCT).append('\n')
                    .append("Board: ").append(Build.BOARD).append('\n')
                    .append("Hardware: ").append(Build.HARDWARE).append('\n')
                    .append("Display: ").append(Build.DISPLAY).append('\n')
                    .append("Fingerprint: ").append(Build.FINGERPRINT).append('\n')
                    .append("Android: ").append(Build.VERSION.RELEASE).append(" SDK ").append(Build.VERSION.SDK_INT).append('\n')
                    .append("ABIs: ").append(Arrays.toString(Build.SUPPORTED_ABIS)).append("\n\n");
                info.append("=== PACKAGES VISIBLE TO APP ===\n");
                for (android.content.pm.ApplicationInfo app : getPackageManager().getInstalledApplications(0))
                    info.append(app.packageName).append('\n');
                info.append("\n=== AUDIO DEVICES ===\n");
                AudioManager am = (AudioManager)getSystemService(Context.AUDIO_SERVICE);
                info.append("Music volume: ").append(am.getStreamVolume(AudioManager.STREAM_MUSIC))
                    .append('/').append(am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).append('\n');
                for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_ALL))
                    info.append("id=").append(d.getId()).append(" type=").append(d.getType())
                        .append(" product=").append(d.getProductName()).append(" address=").append(d.getAddress()).append('\n');
                info.append("\n=== PATH ACCESS ===\n");
                for (String path : new String[]{"/vendor/aptiv","/vendor/aptiv/audio","/vendor/lib","/vendor/lib64","/vendor/bin","/vendor/etc","/system/etc","/odm","/product"}) {
                    File f = new File(path);
                    info.append(path).append(" exists=").append(f.exists()).append(" readable=").append(f.canRead()).append(" directory=").append(f.isDirectory()).append('\n');
                    if (f.isDirectory() && f.canRead()) {
                        File[] children = f.listFiles();
                        if (children != null) for (int i=0; i<Math.min(children.length,40); i++) info.append("  ").append(children[i].getName()).append('\n');
                    }
                }

                File dir = new File(getCacheDir(),"collector");
                dir.mkdirs();
                zipFile = new File(dir,"DargoSystemReport.zip");
                try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(zipFile))) {
                    entry(zip,"report.txt",info.toString());
                    String[][] commands = {
                        {"getprop.txt","getprop"},
                        {"service_list.txt","service list"},
                        {"dumpsys_services.txt","dumpsys -l"},
                        {"audio_dumpsys.txt","dumpsys audio"},
                        {"audio_flinger.txt","dumpsys media.audio_flinger"},
                        {"packages.txt","pm list packages -f"},
                        {"aptiv_paths.txt","ls -la /vendor/aptiv /vendor/aptiv/audio /vendor/lib /vendor/lib64 /vendor/bin"}
                    };
                    for (String[] c : commands) entry(zip,"commands/"+c[0],run(c[1]));
                    entry(zip,"README.txt","Collected with ordinary app privileges. Some commands or paths may be blocked by Android/SELinux. No vehicle settings were changed.\n");
                }
                runOnUiThread(() -> {
                    status.setText("Сбор завершён. Выбери место сохранения ZIP.");
                    Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("application/zip");
                    i.putExtra(Intent.EXTRA_TITLE,"DargoSystemReport.zip");
                    startActivityForResult(i,SAVE_REPORT);
                });
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("Ошибка: "+e.getClass().getSimpleName()+": "+e.getMessage()));
            }
        }).start();
    }

    private String run(String command) {
        FutureTask<String> task = new FutureTask<>(() -> {
            Process p = new ProcessBuilder("sh","-c",command).redirectErrorStream(true).start();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = p.getInputStream()) {
                byte[] b = new byte[4096]; int n;
                while ((n=in.read(b))!=-1 && out.size()<1048576) out.write(b,0,Math.min(n,1048576-out.size()));
            }
            p.waitFor();
            return out.toString("UTF-8");
        });
        new Thread(task).start();
        try { return task.get(8,TimeUnit.SECONDS); }
        catch(Exception e) { return "Unavailable / blocked / timeout: "+e.getClass().getSimpleName()+"\n"; }
    }

    private void entry(ZipOutputStream z,String name,String text) throws IOException {
        z.putNextEntry(new ZipEntry(name));
        z.write(text.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==SAVE_REPORT && resultCode==RESULT_OK && data!=null && data.getData()!=null) {
            try (InputStream in=new FileInputStream(zipFile); OutputStream out=getContentResolver().openOutputStream(data.getData())) {
                byte[] b=new byte[8192]; int n; while((n=in.read(b))!=-1) out.write(b,0,n);
                status.setText("Отчёт сохранён. Прикрепи DargoSystemReport.zip в чат.");
            } catch(Exception e) { status.setText("Ошибка сохранения: "+e.getMessage()); }
        }
    }
}
