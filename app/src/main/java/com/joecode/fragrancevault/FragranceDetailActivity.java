package com.joecode.fragrancevault;

import android.os.Bundle;
import android.webkit.WebView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FragranceDetailActivity extends AppCompatActivity {

    private Map<String, Object> fragrance;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fragrance_detail);

        fragrance = (HashMap<String, Object>) getIntent().getSerializableExtra("fragrance");
        if (fragrance == null) { finish(); return; }

        setupUI();
        setupMap();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    private void setupUI() {
        String name = (String) fragrance.get("name");
        String brand = (String) fragrance.get("brand");
        String year = String.valueOf(fragrance.get("year"));
        String oilType = (String) fragrance.get("oilType");
        String gender = (String) fragrance.get("gender");
        String longevity = (String) fragrance.get("longevity");
        String sillage = (String) fragrance.get("sillage");
        String country = (String) fragrance.get("country");
        String price = String.valueOf(fragrance.get("price"));
        String imageUrl = (String) fragrance.get("imageUrl");

        ((TextView) findViewById(R.id.tvName)).setText(name);
        ((TextView) findViewById(R.id.tvBrand)).setText(brand);
        ((TextView) findViewById(R.id.tvYear)).setText(year);
        ((TextView) findViewById(R.id.tvOilType)).setText(oilType);
        ((TextView) findViewById(R.id.tvGender)).setText(gender);
        ((TextView) findViewById(R.id.tvLongevity)).setText(longevity != null ? longevity : "—");
        ((TextView) findViewById(R.id.tvSillage)).setText(sillage != null ? sillage : "—");
        ((TextView) findViewById(R.id.tvPrice)).setText(price != null ? "$" + price : "—");
        ((TextView) findViewById(R.id.tvCountry)).setText(country != null ? country : "—");

        // Perfumer
        Object perfumerObj = fragrance.get("perfumers");
        if (perfumerObj != null) {
            ((TextView) findViewById(R.id.tvPerfumer)).setText("By " + perfumerObj.toString());
        }

        // Image
        if (imageUrl != null && !imageUrl.isEmpty()) {
            if (imageUrl.endsWith(".jpg")) imageUrl = imageUrl.replace(".jpg", ".webp");
            Glide.with(this).load(imageUrl).into((ImageView) findViewById(R.id.ivBottle));
        }

        // Accords
        Object accordsObj = fragrance.get("mainAccords");
        if (accordsObj instanceof List) {
            LinearLayout container = findViewById(R.id.accordsContainer);
            List<String> accords = (List<String>) accordsObj;
            for (String accord : accords) {
                TextView chip = new TextView(this);
                chip.setText(accord);
                chip.setTextColor(0xFFC9A96E);
                chip.setTextSize(12);
                chip.setPadding(24, 8, 24, 8);
                chip.setBackgroundResource(R.drawable.chip_unselected);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                params.setMargins(0, 0, 12, 8);
                chip.setLayoutParams(params);
                container.addView(chip);
            }
        }

        // Notes
        Object notesObj = fragrance.get("notes");
        if (notesObj instanceof Map) {
            Map<String, Object> notes = (Map<String, Object>) notesObj;
            ((TextView) findViewById(R.id.tvTopNotes)).setText(extractNoteNames(notes.get("Top")));
            ((TextView) findViewById(R.id.tvMiddleNotes)).setText(extractNoteNames(notes.get("Middle")));
            ((TextView) findViewById(R.id.tvBaseNotes)).setText(extractNoteNames(notes.get("Base")));
        }

        // Seasons
        Object seasonsObj = fragrance.get("seasonRanking");
        if (seasonsObj instanceof List) {
            List<Map<String, Object>> seasons = (List<Map<String, Object>>) seasonsObj;
            StringBuilder sb = new StringBuilder();
            for (Map<String, Object> season : seasons) {
                if (sb.length() > 0) sb.append("  ·  ");
                sb.append(capitalize(String.valueOf(season.get("name"))));
            }
            ((TextView) findViewById(R.id.tvSeasons)).setText(sb.toString());
        }
    }

    private void setupMap() {
        WebView mapWebView = findViewById(R.id.mapWebView);
        mapWebView.getSettings().setJavaScriptEnabled(true);
        mapWebView.getSettings().setDomStorageEnabled(true);
        mapWebView.setBackgroundColor(0xFF111111);

        String country = (String) fragrance.get("country");
        String countryLower = country != null ? country.toLowerCase().trim() : "";

        String html = "<!DOCTYPE html><html><head><style>" +
                "*{margin:0;padding:0;box-sizing:border-box;}" +
                "body{background:#111111;width:100%;height:260px;overflow:hidden;}" +
                "svg{width:100%;height:260px;}" +
                ".country{fill:#2a2a2a;stroke:#111111;stroke-width:0.3;}" +
                ".highlight{fill:#C9A96E;stroke:#111111;stroke-width:0.3;" +
                "filter:drop-shadow(0px 0px 4px #C9A96E);}" +
                "</style></head><body>" +
                "<div id='map' style='width:100%;height:260px;'></div>" +
                "<script src='https://d3js.org/d3.v7.min.js'></script>" +
                "<script src='https://cdn.jsdelivr.net/npm/topojson@3/dist/topojson.min.js'></script>" +
                "<script>" +
                "var highlightCountry='" + countryLower + "';" +
                "var countryIds={" +
                "'france':250,'italy':380,'usa':840,'united states':840," +
                "'uk':826,'united kingdom':826,'germany':276,'spain':724," +
                "'switzerland':756,'uae':784,'united arab emirates':784," +
                "'qatar':634,'saudi arabia':682,'egypt':818,'japan':392," +
                "'china':156,'india':356,'brazil':76,'australia':36," +
                "'canada':124,'russia':643,'netherlands':528,'belgium':56," +
                "'austria':40,'portugal':620,'sweden':752,'norway':578," +
                "'denmark':208,'poland':616,'turkey':792,'south korea':410," +
                "'mexico':484,'argentina':32,'morocco':504,'tunisia':788" +
                "};" +
                "var targetId=countryIds[highlightCountry.trim()]||0;" +
                "console.log('country:'+highlightCountry+' id:'+targetId);" +
                "var width=window.innerWidth,height=260;" +
                "var svg=d3.select('#map').append('svg').attr('width',width).attr('height',height);" +
                "var projection=d3.geoNaturalEarth1().scale(width/6).translate([width/2,height/2]);" +
                "var path=d3.geoPath().projection(projection);" +
                "d3.json('https://cdn.jsdelivr.net/npm/world-atlas@2/countries-110m.json')" +
                ".then(function(world){" +
                "var countries=topojson.feature(world,world.objects.countries);" +
                "svg.selectAll('path').data(countries.features).enter()" +
                ".append('path')" +
                ".attr('class',function(d){" +
                "return +d.id===targetId?'highlight':'country';})" +
                ".attr('d',path);" +
                "});" +
                "</script></body></html>";

        mapWebView.loadDataWithBaseURL(
                "https://d3js.org", html, "text/html", "UTF-8", null);
    }

    private String extractNoteNames(Object notesObj) {
        if (!(notesObj instanceof List)) return "—";
        List<Map<String, Object>> notes = (List<Map<String, Object>>) notesObj;
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> note : notes) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(note.get("name"));
        }
        return sb.length() > 0 ? sb.toString() : "—";
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}