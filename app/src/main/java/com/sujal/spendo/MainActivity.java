package com.sujal.spendo;

import android.content.ClipData;
import android.content.ContentResolver;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.core.content.IntentCompat;
import androidx.lifecycle.ViewModelProvider;

public class MainActivity extends ComponentActivity {
    private ScanViewModel scanner;
    private TextView title;
    private TextView body;
    private View progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        title = findViewById(R.id.title);
        body = findViewById(R.id.body);
        progress = findViewById(R.id.progress);

        scanner = new ViewModelProvider(this).get(ScanViewModel.class);
        scanner.getResult().observe(this, this::render);
        if (scanner.getResult().getValue() == null && Intent.ACTION_SEND.equals(getIntent().getAction())) {
            scanner.read(sharedImage(getIntent()));
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            setIntent(intent);
            findViewById(R.id.page).scrollTo(0, 0);
            scanner.read(sharedImage(intent));
        }
    }

    private static Uri sharedImage(Intent intent) {
        String type = intent.getType();
        if (type == null || !type.startsWith("image/")) {
            return null;
        }

        Uri uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri.class);
        ClipData clip = intent.getClipData();
        if (uri == null && clip != null && clip.getItemCount() == 1) {
            uri = clip.getItemAt(0).getUri();
        }
        // Use the sender's temporary read grant. Never open a raw file path.
        return uri != null && ContentResolver.SCHEME_CONTENT.equals(uri.getScheme()) ? uri : null;
    }

    private void render(ScanViewModel.Result result) {
        boolean reading = result.status == ScanViewModel.Status.READING;
        progress.setVisibility(reading ? View.VISIBLE : View.GONE);
        body.setVisibility(reading ? View.GONE : View.VISIBLE);
        body.setTextIsSelectable(result.status == ScanViewModel.Status.SUCCESS);

        switch (result.status) {
            case READING:
                title.setText(R.string.reading);
                body.setText(null);
                break;
            case SUCCESS:
                title.setText(R.string.result_title);
                body.setText(result.text);
                break;
            case EMPTY:
                title.setText(R.string.empty_title);
                body.setText(R.string.empty_body);
                break;
            case ERROR:
                title.setText(R.string.error_title);
                body.setText(R.string.error_body);
                break;
        }
    }
}
