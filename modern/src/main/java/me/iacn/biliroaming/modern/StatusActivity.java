package me.iacn.biliroaming.modern;

import android.app.Activity;
import me.iacn.biliroaming.R;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

public final class StatusActivity extends Activity {
    private static volatile XposedService current;
    private static volatile java.lang.ref.WeakReference<StatusActivity> visible = new java.lang.ref.WeakReference<>(null);
    private static boolean registered;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private TextView status;
    private int generation;

    private static final class Listener implements XposedServiceHelper.OnServiceListener {
        @Override public void onServiceBind(XposedService service) {
            current = service;
            notifyVisible();
        }
        @Override public void onServiceDied(XposedService service) {
            if (current == service) current = null;
            notifyVisible();
        }
        private void notifyVisible() {
            StatusActivity screen = visible.get();
            if (screen != null) screen.runOnUiThread(screen::refresh);
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!registered) {
            XposedServiceHelper.registerListener(new Listener());
            registered = true;
        }
        ScrollView scroll = new ScrollView(this);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        panel.setPadding(pad, pad * 3, pad, pad * 2);
        TextView title = new TextView(this);
        title.setText(R.string.modern_name);
        title.setTextSize(24);
        panel.addView(title);
        status = new TextView(this);
        status.setTextSize(17);
        status.setTextIsSelectable(true);
        status.setPadding(0, pad, 0, pad);
        panel.addView(status);
        Button refresh = new Button(this);
        refresh.setText("刷新状态");
        refresh.setOnClickListener(v -> refresh());
        panel.addView(refresh);
        TextView hint = new TextView(this);
        hint.setText(R.string.modern_description);
        panel.addView(hint);
        TextView info = new TextView(this);
        info.setText("诊断日志已开启 · BiliRoaming102\n可在 LSPosed 模块日志查看启动与资源检查结果");
        panel.addView(info);
        scroll.addView(panel);
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        visible = new java.lang.ref.WeakReference<>(this);
        refresh();
    }
    @Override protected void onPause() {
        if (visible.get() == this) visible.clear();
        generation++;
        super.onPause();
    }
    @Override protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }

    private void refresh() {
        if (visible.get() != this) return;
        int request = ++generation;
        XposedService service = current;
        if (service == null) {
            status.setText("等待框架连接。请在管理器启用本模块并勾选哔哩哔哩，然后重新打开此页面。");
            return;
        }
        worker.execute(() -> {
            StringBuilder result = new StringBuilder();
            try {
                int api = service.getApiVersion();
                result.append("框架已连接 · ").append(service.getFrameworkName()).append(" · API ").append(api);
                var scope = new ArrayList<>(service.getScope());
                scope.retainAll(Targets.PACKAGES);
                result.append("\n\n作用域：").append(scope.isEmpty() ? "未选择" : String.join("、", scope));
                if (api < 102) result.append("\n需要 API 102 或更高版本");
                if (api >= 102) {
                    var processes = new ArrayList<String>();
                    for (var target : service.getRunningTargets()) {
                        String name = target.getProcessName();
                        if (Targets.PACKAGES.stream().anyMatch(pkg -> Targets.accepts(pkg, name))) {
                            String state = switch (target.getState()) {
                                case UP_TO_DATE -> "正在运行当前版本";
                                case STALE -> "仍在运行旧版，请重启客户端";
                                case RELOADING -> "重新加载中";
                                case FAILED -> "重新加载失败";
                                default -> "未知状态";
                            };
                            processes.add(name + " · " + state + " · PID " + target.getPid());
                        }
                    }
                    result.append("\n\n运行目标：\n").append(processes.isEmpty() ? "未发现，请冷启动客户端" : String.join("\n", processes));
                }
            } catch (RuntimeException e) {
                result.append("\n查询失败：").append(e.getClass().getSimpleName());
            }
            if (me.iacn.biliroaming.BuildConfig.DEBUG) android.util.Log.i("BiliRoaming102", "status " + result.toString().replace('\n', ' '));
            runOnUiThread(() -> { if (generation == request) status.setText(result); });
        });
    }
}
