package com.wswdteam.applist;

import static android.view.View.GONE;
import static com.wswdteam.applist.AppListApp.FAVORITE_LETTER;
import static com.wswdteam.applist.AppListApp.FAV_APP_NUM;
import static com.wswdteam.applist.AppListApp.SETTINGS_FAV_APP_TAG;
import static com.wswdteam.applist.AppListApp.adaptiveIconColor;
import static com.wswdteam.applist.AppListApp.allAppData;
import static com.wswdteam.applist.AppListApp.allApplicationsList;
import static com.wswdteam.applist.AppListApp.appIconCache;
import static com.wswdteam.applist.AppListApp.defaultBackGroundColor;
import static com.wswdteam.applist.AppListApp.defaultFontSize;
import static com.wswdteam.applist.AppListApp.defaultIconColor;
import static com.wswdteam.applist.AppListApp.defaultLetterColor;
import static com.wswdteam.applist.AppListApp.defaultPlusFontSize;
import static com.wswdteam.applist.AppListApp.defaultPlusFontSizeTitle;
import static com.wswdteam.applist.AppListApp.defaultTextColor;
import static com.wswdteam.applist.AppListApp.generateAppList;
import static com.wswdteam.applist.AppListApp.getSettingsMain;
import static com.wswdteam.applist.AppListApp.runAndQuit;
import static com.wswdteam.applist.AppListApp.setColors;
import static com.wswdteam.applist.AppListApp.hideKeyboard;
import static com.wswdteam.applist.AppListApp.iconSize;
import static com.wswdteam.applist.AppListApp.packageMan;
import static com.wswdteam.applist.AppListApp.sharedPreferences;
import static com.wswdteam.applist.AppListApp.syslog;
import static com.wswdteam.applist.AppListApp.systemMessage;
import static com.wswdteam.applist.AppListApp.textColorMode;
import static com.wswdteam.applist.AppListApp.startedAndroidApp;
import static com.wswdteam.applist.IconManagement.getDrawableTxT;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.SearchView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.Locale;

//
// App lista előkészítése
//
public class AppListActivity extends AppCompatActivity {

    final ArrayList<String> allappList = new ArrayList<>();
    final ArrayList<String> appList = new ArrayList<>();
    final ArrayList<String> appPackList = new ArrayList<>();
    final ArrayList<String> letterList = new ArrayList<>();

    final ArrayList<String> allappListBackup = new ArrayList<>();
    final ArrayList<String> appListBackup = new ArrayList<>();
    final ArrayList<String> appPackListBackup = new ArrayList<>();
    int defaultIconWidth = 0;private final Handler clickHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingIntentRunnable;
    private GestureDetector gestureDetector;
    private long doubleTapTimeoutMs;



    @SuppressLint({"MissingInflatedId", "PrivateResource"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_app_list);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.allAppLayout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        gestureDetector = GestureManagerMain.create(this, new GestureManagerMain.Callback() {
            @Override
            public void onLeft() {}
            @Override
            public void onRight() {}
            @Override
            public void onUp() {}
            @Override
            public void onDown() {}
            @Override
            public void onDoubleTap() {
                closeApp();
            }
            @Override
            public void onLongPress() {
                startFavApp();
            }
        });
    }
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (gestureDetector != null) {
            gestureDetector.onTouchEvent(ev);
        }
        return super.dispatchTouchEvent(ev);
    }



    //
    // App lista indítása
    //
    @Override
    protected void onStart() {
        super.onStart();
        doubleTapTimeoutMs = ViewConfiguration.getDoubleTapTimeout();
        syslog(getString(R.string.started_activity) + ": "+ this.getClass().getSimpleName());
    }



    //
    // App lista leállítása
    //
    @Override
    public void onStop() {
        super.onStop();
        cancelPendingIntent();
    }



    //
    // App lista leállítása
    //
    @Override
    public void onDestroy() {
        super.onDestroy();
        cancelPendingIntent();
    }



    //
    //
    //
    public void onResume() {
        super.onResume();

        SearchView sv = findViewById(R.id.allAppListSearch);
        sv.setQuery("", false);
        sv.setIconified(true);
        sv.setOnClickListener(v -> sv.setIconified(false));

        ListView scv = findViewById(R.id.allAppListTable);
        scv.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override
            public void onScroll(AbsListView view, int firstVisibleItem, int visibleItemCount, int totalItemCount) {
            }

            @Override
            public void onScrollStateChanged(AbsListView view, int scrollState) {
                if (scrollState == SCROLL_STATE_TOUCH_SCROLL) {
                    hideKeyboard(AppListActivity.this);
                }
            }
        });

        prepare();
        appListView();
    }


    //
    // előkészítés
    //
    @SuppressLint({"CutPasteId", "UseCompatLoadingForDrawables"})
    public void prepare() {
        // első induláskor betöltés
        generateAppList();
        getSettingsMain(this);
        appIconCache.evictAll();
        setColors(this);

        // teljes háttér színe
        getWindow().getDecorView().setBackgroundColor(defaultBackGroundColor);

        TextView tv = findViewById(R.id.invisibleText);
        defaultFontSize = tv.getTextSize();
        tv.setVisibility(GONE);

        // teljes háttér színe
        ImageView iw = findViewById(R.id.settingsButton);
        iw.setColorFilter(defaultIconColor);
    }



    //
    // App lista nézet készítése
    //
    @SuppressLint("QueryPermissionsNeeded")
    public void appListView() {
        char first = '\0';
        final ListView appTable = findViewById(R.id.allAppListTable);
        final java.util.Map<String, ResolveInfo> appIconMap = new java.util.HashMap<>();
        for (int i = 0; i < allAppData.length; i++) {
            if (i < allApplicationsList.size()) {
                appIconMap.put(allAppData[i][0], allApplicationsList.get(i));
            }
        }

        final var adapterallapp = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, appList) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                String appN = getItem(position);
                View row = super.getView(position, convertView, parent);
                TextView tvt = row.findViewById(android.R.id.text1);
                if (appN != null) {
                    if (appN.isEmpty()) {
                        tvt.setText("");
                        tvt.setCompoundDrawablesRelative(null, null, null, null);
                    } else {
                        if (appN.length() == 1) {
                            tvt.setTextColor(defaultLetterColor);
                            tvt.setText(appN);
                            tvt.setCompoundDrawablesRelative(null, null, null, null);
                        } else {
                            if (textColorMode) {
                                tvt.setTextColor(adaptiveIconColor);
                            } else {
                                tvt.setTextColor(defaultTextColor);
                            }
                            tvt.setText(appN);
                            String cleanAppName = appN.trim();
                            ResolveInfo info = appIconMap.get(cleanAppName);
                            if (info != null) {
                                int padding = iconSize / 2;
                                tvt.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                                // Gyorsítótár kulcs generálása a csomagnév alapján
                                String cacheKey = info.activityInfo.packageName;
                                Drawable ic = appIconCache.get(cacheKey);
                                if (ic == null) {
                                    // Ha még nincs a memóriában, legyártjuk és elmentjük a cache-be
                                    Drawable appI = info.loadIcon(packageMan);
                                    ic = getDrawableTxT(row, appI, iconSize);
                                    appIconCache.put(cacheKey, ic);
                                }
                                tvt.setCompoundDrawablesRelative(ic, null, null, null);
                                tvt.setCompoundDrawablePadding(padding);
                            }
                        }
                    }
                }
                return row;
            }
        };

        final ListView letterTable = findViewById(R.id.allLetterListTable);
        final var adapterletters = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, letterList) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                String appN = getItem(position);
                View row = super.getView(position, convertView, parent);
                TextView tvt = row.findViewById(android.R.id.text1);
                if (appN != null && appN.length() == 1) {
                    tvt.setTextColor(defaultLetterColor);
                    tvt.setText(appN);
                    tvt.setTextAlignment(View.TEXT_ALIGNMENT_TEXT_END);
                    tvt.setCompoundDrawablePadding(0);
                    ViewGroup.LayoutParams params = tvt.getLayoutParams();
                    int totalH = parent.getHeight();
                    if (totalH > 0) {
                        int itemC = getCount();
                        int goodItemHeight = (int) (48 * parent.getContext().getResources().getDisplayMetrics().density);
                        int maxItemFit = totalH / goodItemHeight;
                        if (itemC > maxItemFit) {
                            params.height = totalH / itemC;
                        } else {
                            params.height = goodItemHeight;
                        }
                    }
                    tvt.setLayoutParams(params);
                }
                return row;
            }
        };

        appList.clear();
        appPackList.clear();
        allappList.clear();
        letterList.clear();

        // kedvencek keresése
        letterList.add(FAVORITE_LETTER);
        appList.add(FAVORITE_LETTER);
        appPackList.add("");
        allappList.add(null);
        String tag;
        String val;
        for (var i = 0; i < FAV_APP_NUM; i++) {
            tag = SETTINGS_FAV_APP_TAG + i;
            val = sharedPreferences.getString(tag, "");
            if (!val.isEmpty()) {
                for (String[] allAppDatum : allAppData) {
                    String fappName = allAppDatum[0];
                    String pName = allAppDatum[1];
                    if (fappName.equals(val)) {
                        allappList.add(allAppDatum[2]);
                        appList.add(fappName + " ");
                        appPackList.add(pName);
                    }
                }
            }
        }

        // minden alkalmazás
        boolean firstapp = true;
        for (String[] allAppDatum : allAppData) {
            String appName = allAppDatum[0];
            String pName = allAppDatum[1];
            if (first != appName.charAt(0)) {
                first = appName.charAt(0);
                String s = String.valueOf(first);
                if (firstapp) {
                    firstapp = false;
                }
                letterList.add(s);
                appList.add(s);
                appPackList.add("");
                allappList.add(null);
            }
            allappList.add(allAppDatum[2]);
            appList.add(appName + " ");
            appPackList.add(pName);
        }

        letterTable.setAdapter(adapterletters);
        adapterletters.notifyDataSetChanged();
        appTable.setAdapter(adapterallapp);
        adapterallapp.notifyDataSetChanged();
        appListBackup.addAll(appList);
        allappListBackup.addAll(allappList);
        appPackListBackup.addAll(appPackList);

        appTable.setOnItemClickListener((parent, view, position, id) -> {
            String selectedL = (String) (appTable.getItemAtPosition(position));
            for (int i=0; i<allAppData.length; i++) {
                String appName;
                appName = allAppData[i][0];
                if ((selectedL.equals(appName))||(selectedL.equals(appName + " "))) {
                    String pkg = allAppData[i][1];
                    String cls = allAppData[i][2];
                    try {
                        Intent intent;
                        Intent intent1 = getPackageManager().getLaunchIntentForPackage(pkg);
                        if (intent1 != null) {
                            intent1.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            intent = intent1;
                        } else {
                            Intent intent2 = new Intent();
                            intent2.setClassName(pkg, cls);
                            intent2.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            intent = intent2;
                        }
                        pendingIntentRunnable = () -> startIntent(intent);
                        clickHandler.postDelayed(pendingIntentRunnable, doubleTapTimeoutMs);
                        startedAndroidApp = true;
                    } catch (Exception e) {
                        systemMessage(getString(R.string.error_startapp));
                    }
                    i = allAppData.length;
                }
            }
            if (startedAndroidApp) {
                if (runAndQuit) {
                    new Handler(Looper.getMainLooper()).postDelayed(this::closeApp, 2000);
                }
            }

        });

        letterTable.setOnItemClickListener((parent, view, position, id) -> {
            String selectedL = (String) (letterTable.getItemAtPosition(position));
            ListView lv = findViewById(R.id.allAppListTable);
            if (selectedL.equals(FAVORITE_LETTER)) {
                lv.setSelection(0);
            } else {
                var i = 0;
                while (i < appList.size()) {
                    if (selectedL.equals(appList.get(i))) {
                        lv.setSelection(i);
                        i = appList.size();
                    }
                    i++;
                }
            }
        });


        SearchView sv = findViewById(R.id.allAppListSearch);
        sv.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                String nt = newText.toLowerCase(Locale.getDefault());
                appList.clear();
                allappList.clear();
                appPackList.clear();
                ListView lv = findViewById(R.id.allLetterListTable);
                if (nt.isEmpty()) {
                    lv.setVisibility(View.VISIBLE);
                    appList.addAll(appListBackup);
                    allappList.addAll(allappListBackup);
                    appPackList.addAll(appPackListBackup);
                } else {
                    lv.setVisibility(View.INVISIBLE);
                    for (String[] allAppDatum : allAppData) {
                        String appName = allAppDatum[0];
                        String pName = allAppDatum[1];
                        String aName = allAppDatum[2];
                        if (appName.toLowerCase().contains(nt)) {
                            appList.add(appName);
                            appPackList.add(pName);
                            allappList.add(aName);
                        }
                    }
                }
                if (appList.isEmpty()){
                    appList.add("");
                }
                adapterallapp.notifyDataSetChanged();
                return true;
            }
        });

    }



    //
    // app indítás leállítása
    //
    private void cancelPendingIntent() {
        if (pendingIntentRunnable != null) {
            clickHandler.removeCallbacks(pendingIntentRunnable);
            pendingIntentRunnable = null;
        }
    }



    //
    // beállítások
    //
    public void startSettingsActivity(View v) {
        startActivity(new Intent(this, SettingsActivity.class));
    }



    //
    // kedvencek
    //
    public void startFavApp() {
        startActivity(new Intent(this, FavoritesAddAppActivity.class));
    }



    //
    // app start
    //
    public void startIntent(Intent intent) {
        if (!isFinishing() || !isDestroyed()) {
            startActivity(intent);
        }
    }



    //
    // App lista kilépés
    //
    public void closeAppViewButton(View view) {
        //this.finish();
        closeApp();
    }



    //
    // App lista kilépés
    //
    public void closeApp() {
        //this.finish();
        cancelPendingIntent();
        finishAffinity();
        finishAndRemoveTask();
        //System.exit(0);
    }

}