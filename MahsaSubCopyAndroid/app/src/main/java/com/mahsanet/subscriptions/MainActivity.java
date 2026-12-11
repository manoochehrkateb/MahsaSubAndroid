package com.mahsanet.subscriptions;

import android.app.Activity;
import android.util.Base64;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String[] SUBSCRIPTIONS = {
            "https://raw.githubusercontent.com/mahsanet/MahsaFreeConfig/main/mci/sub_1.txt",
            "https://raw.githubusercontent.com/mahsanet/MahsaFreeConfig/main/mtn/sub_1.txt"
    };

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<String> decodedFiles = new ArrayList<>();
    private TextView status;
    private TextView preview;
    private ProgressBar progress;
    private Button copyButton;
    private Button refreshButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int padding = dp(24);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(padding, padding, padding, padding);

        TextView title = new TextView(this);
        title.setText("Mahsa Subscriptions");
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        content.addView(title);

        TextView description = new TextView(this);
        description.setText("Download and decode both subscriptions, then import them in v2rayN.");
        description.setTextSize(16);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        descriptionParams.topMargin = dp(8);
        content.addView(description, descriptionParams);

        progress = new ProgressBar(this);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        progressParams.gravity = Gravity.CENTER_HORIZONTAL;
        progressParams.topMargin = dp(16);
        content.addView(progress, progressParams);

        status = new TextView(this);
        status.setTextSize(15);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = dp(12);
        content.addView(status, statusParams);

        preview = new TextView(this);
        preview.setTextSize(13);
        preview.setTextIsSelectable(true);
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(preview);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
        previewParams.topMargin = dp(12);
        content.addView(scrollView, previewParams);

        refreshButton = new Button(this);
        refreshButton.setText("Refresh subscriptions");
        content.addView(refreshButton);

        copyButton = new Button(this);
        copyButton.setText("Copy for v2rayN");
        copyButton.setEnabled(false);
        content.addView(copyButton);

        setContentView(content);
        refreshButton.setOnClickListener(view -> refreshSubscriptions());
        copyButton.setOnClickListener(view -> copySubscriptions());
        refreshSubscriptions();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private void refreshSubscriptions() {
        setLoading(true);
        status.setText("Downloading subscriptions...");
        preview.setText("");
        executor.execute(() -> {
            try {
                List<String> results = new ArrayList<>();
                for (String subscription : SUBSCRIPTIONS) {
                    results.add(downloadAndDecode(subscription));
                }
                mainHandler.post(() -> {
                    decodedFiles.clear();
                    decodedFiles.addAll(results);
                    String combined = joinLines(decodedFiles);
                    preview.setText(combined);
                    status.setText("Loaded " + countLines(combined) + " server URLs from both files.");
                    copyButton.setEnabled(!combined.isEmpty());
                    setLoading(false);
                });
            } catch (IOException | IllegalArgumentException | IllegalStateException exception) {
                mainHandler.post(() -> {
                    decodedFiles.clear();
                    copyButton.setEnabled(false);
                    preview.setText("");
                    status.setText("Could not load subscriptions: " + exception.getMessage());
                    setLoading(false);
                });
            }
        });
    }

    private String downloadAndDecode(String address) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(20000);
        connection.setRequestProperty("User-Agent", "MahsaSubscriptions/1.0");
        try {
            int responseCode = connection.getResponseCode();
            if (responseCode < 200 || responseCode >= 300) {
                throw new IOException("HTTP " + responseCode + " from " + address);
            }
            String encoded;
            try (InputStream input = connection.getInputStream();
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                }
                encoded = output.toString(StandardCharsets.UTF_8.name());
            }
            String normalized = encoded.replaceAll("\\s", "").replace('-', '+').replace('_', '/');
            return new String(Base64.decode(normalized, Base64.DEFAULT), StandardCharsets.UTF_8).trim();
        } finally {
            connection.disconnect();
        }
    }

    private void copySubscriptions() {
        String combined = joinLines(decodedFiles).trim();
        if (combined.isEmpty()) {
            status.setText("Nothing to copy. Refresh the subscriptions first.");
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("Mahsa subscription URLs", combined));
        status.setText("Copied " + countLines(combined)
                + " server URLs. In v2rayN, choose Servers - Import bulk URLs from clipboard.");
    }

    private int countLines(String value) {
        if (value.isEmpty()) return 0;
        return value.split("\\R").length;
    }

    private String joinLines(List<String> lines) {
        StringBuilder result = new StringBuilder();
        for (String line : lines) {
            if (result.length() > 0) result.append('\n');
            result.append(line);
        }
        return result.toString();
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        refreshButton.setEnabled(!loading);
        copyButton.setEnabled(!loading && !decodedFiles.isEmpty());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
