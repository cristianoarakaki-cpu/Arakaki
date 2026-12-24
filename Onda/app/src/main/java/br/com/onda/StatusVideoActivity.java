package br.com.onda;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.core.content.FileProvider;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.Transformer;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@UnstableApi
public final class StatusVideoActivity extends Activity {
    private static final int[] SECONDS = {30, 15, 60, 0};
    private final ExecutorService inspection = Executors.newSingleThreadExecutor();
    private Uri source;
    private File folder;
    private long duration;
    private int preset, part, total;
    private Transformer active;
    private TextView status;
    private LinearLayout clips;
    private Button start, mode;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        source = getIntent().getData();
        preset = getIntent().getBooleanExtra("convert_full", false) ? 3 : 0;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        Ui.background(root);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            root.setPadding(Ui.dp(this, 16), insets.getSystemWindowInsetTop(),
                    Ui.dp(this, 16), insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(root);
        root.addView(Ui.button(this, "Voltar", view -> finish()));
        root.addView(Ui.text(this, "Converter ou dividir vídeo", 22, Ui.TEXT));
        mode = Ui.button(this, label(), view -> chooseMode());
        root.addView(mode);
        status = Ui.text(this, "Conferindo vídeo…", 14, Ui.TEXT);
        root.addView(status);
        start = Ui.button(this, "Gerar partes", view -> {
            if (mode.isEnabled()) generate();
            else cancel();
        });
        start.setEnabled(false);
        mode.setEnabled(false);
        root.addView(start);
        ScrollView scroll = new ScrollView(this);
        clips = new LinearLayout(this);
        clips.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(clips);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        inspection.execute(() -> inspect());
    }

    private String label() {
        if (preset == 3) return "Vídeo inteiro • MP4 H.264";
        return preset == 0 ? "WhatsApp Status • 30 segundos" : "Duração • " + SECONDS[preset] + " segundos";
    }

    private void chooseMode() {
        new AlertDialog.Builder(this).setTitle("Duração de cada parte")
                .setSingleChoiceItems(new String[]{"WhatsApp Status • 30 s", "15 segundos", "60 segundos", "Vídeo inteiro em MP4"}, preset,
                    (dialog, index) -> {
                        preset = index;
                        mode.setText(label());
                        dialog.dismiss();
                    }).setNegativeButton("Cancelar", null).show();
    }

    private void inspect() {
        long length = 0;
        if (source != null && ("content".equals(source.getScheme()) || "file".equals(source.getScheme()))) {
            MediaMetadataRetriever meta = new MediaMetadataRetriever();
            try {
                meta.setDataSource(this, source);
                if ("yes".equals(meta.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)))
                    length = Long.parseLong(meta.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
            } catch (RuntimeException ignored) {
                // Invalid or inaccessible sources cannot be exported.
            } finally {
                try { meta.release(); } catch (Exception ignored) {}
            }
        }
        long result = length;
        runOnUiThread(() -> {
            if (isDestroyed() || isFinishing()) return;
            duration = result;
            start.setEnabled(duration > 0);
            mode.setEnabled(duration > 0);
            status.setText(duration > 0 ? "Escolha o vídeo inteiro em MP4 ou partes para compartilhar."
                    : "Não foi possível ler este vídeo.");
        });
    }

    private void generate() {
        if (duration <= 0) return;
        long interval = preset == 3 ? duration : SECONDS[preset] * 1000L;
        long count = 1 + (duration - 1) / interval;
        if (count > Integer.MAX_VALUE) {
            status.setText("O vídeo é longo demais para esta duração.");
            return;
        }
        File base = new File(getCacheDir(), "shares");
        folder = new File(base, "status-" + UUID.randomUUID());
        if (!folder.mkdirs()) {
            status.setText("Não foi possível preparar a pasta temporária.");
            return;
        }
        File[] expired = base.listFiles(file -> file.isDirectory() && file.getName().startsWith("status-")
                && System.currentTimeMillis() - file.lastModified() > 86_400_000L);
        if (expired != null) for (File old : expired) {
            File[] children = old.listFiles();
            if (children != null) for (File file : children) file.delete();
            old.delete();
        }
        clips.removeAllViews();
        part = 0;
        total = (int) count;
        mode.setEnabled(false);
        start.setText("Cancelar");
        export(interval);
    }

    private String outputName() {
        return preset == 3 ? "Video-convertido.mp4" : String.format(Locale.ROOT, "Status-%03d.mp4", part + 1);
    }

    private void export(long interval) {
        long from = part * interval;
        long to = Math.min(duration, from + interval);
        File target = new File(folder, outputName());
        try {
            DownloadStorage.check(folder, 0);
            MediaItem media = new MediaItem.Builder().setUri(source).setClippingConfiguration(
                    new MediaItem.ClippingConfiguration.Builder().setStartPositionMs(from).setEndPositionMs(to).build()).build();
            active = new Transformer.Builder(this).setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC).addListener(new Transformer.Listener() {
                        @Override public void onCompleted(Composition composition, ExportResult result) {
                            if (active == null || isDestroyed()) return;
                            active = null;
                            int number = ++part;
                            clips.addView(Ui.button(StatusVideoActivity.this,
                                    preset == 3 ? "Compartilhar MP4 convertido" : "Compartilhar parte " + number + " de " + total, view -> share(target)));
                            if (number == total) finishExport(preset == 3 ? "Vídeo convertido. Compartilhe o MP4." : total + " partes prontas. Envie na ordem.");
                            else {
                                File batch = folder;
                                clips.post(() -> {
                                    if (!isDestroyed() && !isFinishing() && !mode.isEnabled()
                                            && folder.equals(batch)) export(interval);
                                });
                            }
                        }
                        @Override public void onError(Composition composition, ExportResult result, ExportException error) {
                            if (active == null || isDestroyed()) return;
                            active = null;
                            target.delete();
                            finishExport("Falha na parte " + (part + 1) + ". Confira o formato ou o espaço livre.");
                        }
                    }).build();
            status.setText("Preparando parte " + (part + 1) + " de " + total + "…");
            active.start(new EditedMediaItem.Builder(media).build(), target.getPath());
        } catch (IOException | RuntimeException error) {
            if (active != null) active.cancel();
            active = null;
            target.delete();
            finishExport(DownloadFailure.describe("Dividir vídeo", error));
        }
    }

    private void cancel() {
        if (active != null) {
            active.cancel();
            active = null;
            new File(folder, outputName()).delete();
        }
        finishExport("Processo cancelado. As partes concluídas estão disponíveis.");
    }

    private void finishExport(String message) {
        mode.setEnabled(true);
        start.setText("Gerar partes");
        status.setText(message);
    }

    private void share(File target) {
        try {
            Uri file = FileProvider.getUriForFile(this, getPackageName() + ".share", target);
            Intent intent = new Intent(Intent.ACTION_SEND).setType("video/mp4").putExtra(Intent.EXTRA_STREAM, file)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.setClipData(ClipData.newRawUri("Parte do vídeo", file));
            startActivity(Intent.createChooser(intent, preset == 3 ? "Compartilhar MP4" : "Enviar parte para o WhatsApp"));
        } catch (RuntimeException error) {
            status.setText("Não foi possível compartilhar esta parte. Gere o arquivo novamente.");
        }
    }

    @Override protected void onDestroy() {
        if (active != null) cancel();
        inspection.shutdownNow();
        super.onDestroy();
    }
}
