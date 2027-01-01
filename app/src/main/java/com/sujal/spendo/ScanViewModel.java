package com.sujal.spendo;

import android.app.Application;
import android.net.Uri;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ScanViewModel extends AndroidViewModel {
    enum Status { READING, SUCCESS, EMPTY, ERROR }

    static final class Result {
        final Status status;
        final String text;

        Result(Status status, String text) {
            this.status = status;
            this.text = text;
        }
    }

    private final MutableLiveData<Result> result = new MutableLiveData<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private int requestId;

    public ScanViewModel(Application application) {
        super(application);
    }

    LiveData<Result> getResult() {
        return result;
    }

    void read(Uri uri) {
        int currentId = ++requestId;
        if (uri == null) {
            result.setValue(new Result(Status.ERROR, ""));
            return;
        }

        result.setValue(new Result(Status.READING, ""));
        worker.execute(() -> {
            Result scan = recognize(uri);
            ContextCompat.getMainExecutor(getApplication()).execute(() -> {
                // A newer share may have arrived while ML Kit was working.
                if (currentId == requestId) {
                    result.setValue(scan);
                }
            });
        });
    }

    private Result recognize(Uri uri) {
        // Both opening the sender's URI and waiting for OCR happen off the UI thread.
        try (TextRecognizer recognizer =
                     TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)) {
            InputImage image = InputImage.fromFilePath(getApplication(), uri);
            String text = Tasks.await(recognizer.process(image)).getText();
            return new Result(text.trim().isEmpty() ? Status.EMPTY : Status.SUCCESS, text);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Result(Status.ERROR, "");
        } catch (IOException | ExecutionException | RuntimeException e) {
            // The sender can revoke access, or the image may not decode.
            return new Result(Status.ERROR, "");
        }
    }

    @Override
    protected void onCleared() {
        requestId++;
        worker.shutdownNow();
    }
}
