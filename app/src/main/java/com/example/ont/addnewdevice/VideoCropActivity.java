package com.example.ont.addnewdevice;

import android.content.Intent;
import android.graphics.RectF;
import android.media.MediaCodec;
import android.media.MediaCodecInfo; // Tarvitaan mahdollisesti väriavaruuksien tarkistukseen
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.os.Bundle;import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ont.CropOverlayView;
import com.example.ont.R;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VideoCropActivity extends AppCompatActivity {

    private static final String TAG = "VideoCropActivity";
    private static final int TIMEOUT_USEC = 10000; // 10ms

    private VideoView videoView;
    private Button buttonCrop;
    private String videoPath;
    private CropOverlayView cropOverlay;

    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean muxerStarted = false; // Siirretty luokkatasolle, jotta sitä voidaan käyttää finally-lohkossa

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_preview);

        videoView = findViewById(R.id.videoView);
        buttonCrop = findViewById(R.id.buttonCrop);
        cropOverlay = findViewById(R.id.cropOverlay);

        videoPath = getIntent().getStringExtra("videoPath");
        if (videoPath == null) {
            Toast.makeText(this, "No video found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        videoView.setVideoPath(videoPath);
        videoView.setOnPreparedListener(mp -> {
            // cropOverlay.setVideoDimensions(mp.getVideoWidth(), mp.getVideoHeight()); // Voisit asettaa tässä
            mp.start();
        });

        buttonCrop.setOnClickListener(v -> {
            buttonCrop.setEnabled(false);
            Toast.makeText(this, "Cropping started...", Toast.LENGTH_SHORT).show();
            cropVideoWithMediaCodec();
        });
    }

    private void cropVideoWithMediaCodec() {
        RectF cropRect = cropOverlay.getCropRect();

        MediaExtractor tempExtractor = new MediaExtractor();
        int originalVideoWidth = 0;
        int originalVideoHeight = 0;
        try {
            tempExtractor.setDataSource(videoPath);
            for (int i = 0; i < tempExtractor.getTrackCount(); i++) {
                MediaFormat format = tempExtractor.getTrackFormat(i);
                String mime = format.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("video/")) {
                    originalVideoWidth = format.getInteger(MediaFormat.KEY_WIDTH);
                    originalVideoHeight = format.getInteger(MediaFormat.KEY_HEIGHT);
                    break;
                }
            }
        } catch (IOException e) {
            Log.e(TAG, "Error getting video dimensions", e);
            showError("Error getting video dimensions.");
            buttonCrop.setEnabled(true);
            return;
        } finally {
            tempExtractor.release();
        }

        if (originalVideoWidth == 0 || originalVideoHeight == 0) {
            showError("Could not determine video dimensions.");
            buttonCrop.setEnabled(true);
            return;
        }

        // Skaalaa CropOverlayView:n RectF videon todellisiin mittoihin
        // TARKISTA TÄMÄ LOGIIKKA HUOLELLA!
        float overlayViewWidth = videoView.getWidth(); // Käytä VideoView:n todellista leveyttä
        float overlayViewHeight = videoView.getHeight(); // Käytä VideoView:n todellista korkeutta

        if (overlayViewWidth == 0 || overlayViewHeight == 0) {
            // Jos VideoView ei ole vielä layoutattu, mitat voivat olla 0.
            // Tämä voi tapahtua, jos cropVideoWithMediaCodec kutsutaan liian aikaisin.
            // Harkitse mittojen hakemista videoView.post(() -> { ... }) sisällä
            // tai varmista, että VideoView on piirretty.
            Log.w(TAG, "VideoView dimensions are zero. Using original video dimensions as fallback for overlay scaling (this might be incorrect).");
            overlayViewWidth = originalVideoWidth; // Vararatkaisu, tämä voi olla väärin jos videota skaalataan
            overlayViewHeight = originalVideoHeight;
        }


        int cropX = (int) (cropRect.left / overlayViewWidth * originalVideoWidth);
        int cropY = (int) (cropRect.top / overlayViewHeight * originalVideoHeight);
        int cropWidth = (int) (cropRect.width() / overlayViewWidth * originalVideoWidth);
        int cropHeight = (int) (cropRect.height() / overlayViewHeight * originalVideoHeight);

        Log.d(TAG, "CropOverlay Rect: " + cropRect.toString());
        Log.d(TAG, "VideoView dimensions: " + overlayViewWidth + "x" + overlayViewHeight);
        Log.d(TAG, "Original video dimensions: " + originalVideoWidth + "x" + originalVideoHeight);


        // Varmistetaan, että arvot ovat parillisia ja positiivisia
        cropWidth = Math.max(2, (cropWidth / 2) * 2);
        cropHeight = Math.max(2, (cropHeight / 2) * 2);
        cropX = Math.max(0, (cropX / 2) * 2);
        cropY = Math.max(0, (cropY / 2) * 2);

        // Varmista, että leikkausalue ei ylitä alkuperäisen videon rajoja
        if (cropX + cropWidth > originalVideoWidth) {
            cropWidth = originalVideoWidth - cropX;
            cropWidth = Math.max(2, (cropWidth / 2) * 2); // Varmista parillisuus uudelleen
        }
        if (cropY + cropHeight > originalVideoHeight) {
            cropHeight = originalVideoHeight - cropY;
            cropHeight = Math.max(2, (cropHeight / 2) * 2); // Varmista parillisuus uudelleen
        }


        if (cropWidth <= 0 || cropHeight <= 0) {
            showError("Invalid crop dimensions after calculations: W=" + cropWidth + ", H=" + cropHeight);
            buttonCrop.setEnabled(true);
            return;
        }
        Log.d(TAG, "Calculated Cropping to: x=" + cropX + ", y=" + cropY + ", width=" + cropWidth + ", height=" + cropHeight);

        File outputDir = getExternalFilesDir(Environment.DIRECTORY_MOVIES);
        if (outputDir == null) {
            showError("Cannot access storage.");
            buttonCrop.setEnabled(true);
            return;
        }
        File outputFile = new File(outputDir, "cropped_mediacodec_" + System.currentTimeMillis() + ".mp4");

        final int finalCropX = cropX;
        final int finalCropY = cropY;
        final int finalCropWidth = cropWidth;
        final int finalCropHeight = cropHeight;

        muxerStarted = false; // Nollaa muxerin tila ennen jokaista leikkausta

        executorService.submit(() -> {
            try {
                performVideoCrop(videoPath, outputFile.getAbsolutePath(), finalCropX, finalCropY, finalCropWidth, finalCropHeight);
                mainHandler.post(() -> {
                    Toast.makeText(this, "Cropping succeeded!", Toast.LENGTH_SHORT).show();
                    Intent resultIntent = new Intent();
                    resultIntent.putExtra("croppedVideoPath", outputFile.getAbsolutePath());
                    setResult(RESULT_OK, resultIntent);
                    finish();
                });
            } catch (IOException | IllegalStateException | IllegalArgumentException e) { // Laajenna catch-lohkoa
                Log.e(TAG, "Cropping failed", e);
                if (e instanceof MediaCodec.CodecException) {
                    Log.e(TAG, "CodecException Diagnostic Info: " + ((MediaCodec.CodecException) e).getDiagnosticInfo());
                }
                mainHandler.post(() -> {
                    showError("Cropping failed: " + e.getMessage());
                    buttonCrop.setEnabled(true);
                });
            }
        });
    }

    private void performVideoCrop(String inputPath, String outputPath, int cropX, int cropY, int cropWidth, int cropHeight) throws IOException, IllegalStateException, IllegalArgumentException {
        MediaExtractor videoExtractor = null;
        MediaCodec videoDecoder = null;
        MediaCodec videoEncoder = null;
        MediaMuxer muxer = null;

        try {
            videoExtractor = new MediaExtractor();
            videoExtractor.setDataSource(inputPath);

            muxer = new MediaMuxer(outputPath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);

            // --- Videoraidan käsittely ---
            int videoInputTrackIndex = -1;
            MediaFormat videoInputFormat = null;
            for (int i = 0; i < videoExtractor.getTrackCount(); i++) {
                MediaFormat format = videoExtractor.getTrackFormat(i);
                String mime = format.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("video/")) {
                    videoInputFormat = format;
                    videoInputTrackIndex = i;
                    Log.d(TAG, "Original Video Input Format: " + videoInputFormat);
                    break;
                }
            }

            if (videoInputTrackIndex == -1 || videoInputFormat == null) {
                throw new IOException("No video track found in input file");
            }

            videoExtractor.selectTrack(videoInputTrackIndex);

            // --- Enkooderin output-formaatti (leikattu video) ---
            String outputMimeType = videoInputFormat.getString(MediaFormat.KEY_MIME);
            MediaFormat videoOutputFormat = MediaFormat.createVideoFormat(outputMimeType, cropWidth, cropHeight);

            // Väriavaruus (TÄRKEÄ!)
            // Yritä ensin yleisintä joustavaa formaattia, jos enkooderi tukee sitä.
            // Tämä on usein yhteensopiva useimpien dekooderien outputien kanssa (jotka myös käyttävät YUV420-muotoja).
            videoOutputFormat.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);

            int inputBitRate = videoInputFormat.containsKey(MediaFormat.KEY_BIT_RATE) ? videoInputFormat.getInteger(MediaFormat.KEY_BIT_RATE) : 2000000;
            // Skaalaa bittinopeutta hieman leikatun alueen koon mukaan (karkea arvio)
            // double scaleFactor = (double)(cropWidth * cropHeight) / (originalVideoWidth * originalVideoHeight);
            // int outputBitRate = (int) (inputBitRate * scaleFactor * 0.8); // 0.8 on vain kerroin
            // outputBitRate = Math.max(500000, Math.min(outputBitRate, 8000000)); // Rajoita min ja max
            // Yksinkertaisempi: käytä kiinteää tai alkuperäistä, jos se on järkevä.
            videoOutputFormat.setInteger(MediaFormat.KEY_BIT_RATE, Math.max(500000, inputBitRate / 2)); // Esim. puolet alkuperäisestä, väh. 0.5Mbps

            int frameRate = videoInputFormat.containsKey(MediaFormat.KEY_FRAME_RATE) ? videoInputFormat.getInteger(MediaFormat.KEY_FRAME_RATE) : 30;
            videoOutputFormat.setInteger(MediaFormat.KEY_FRAME_RATE, frameRate);
            videoOutputFormat.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1); // Avainkehysten väli (sekunteina)

            Log.d(TAG, "Configuring Video Encoder Output Format: " + videoOutputFormat);

            videoDecoder = MediaCodec.createDecoderByType(videoInputFormat.getString(MediaFormat.KEY_MIME));
            videoDecoder.configure(videoInputFormat, null, null, 0);
            videoDecoder.start();

            // RIVI 235 (tai vastaava):
            videoEncoder = MediaCodec.createEncoderByType(outputMimeType);
            try {
                videoEncoder.configure(videoOutputFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            } catch (MediaCodec.CodecException e) {
                Log.e(TAG, "CodecException during ENCODER CONFIGURE: " + e.getDiagnosticInfo(), e);
                Log.e(TAG, "Failed Encoder Format: " + videoOutputFormat.toString());
                // Lisätietoja: Tarkista, tukeeko laite tätä formaattia
                MediaCodecInfo.CodecCapabilities capabilities = MediaCodecInfo.CodecCapabilities.createFromProfileLevel(outputMimeType, 0, 0);
                if (capabilities != null) {
                    Log.d(TAG, "Encoder capabilities for " + outputMimeType + ": " + capabilities.getMimeType());
                    //Log.d(TAG, "Supported color formats: " + Arrays.toString(capabilities.colorFormats));
                    //Log.d(TAG, "Supported profile levels: " + Arrays.toString(capabilities.profileLevels));
                }
                throw e; // Heitä alkuperäinen poikkeus uudelleen
            }
            videoEncoder.start(); // TÄMÄ ON KRIITTINEN KOHTA VIRHEEN KANNALTA (jos configure onnistui)

            int videoOutputTrackIndex = -1;

            boolean allInputExtracted = false;
            boolean allInputDecodedEOS = false; // Seuraa, onko dekooderilta saatu EOS
            boolean allEncoderInputEOS = false; // Seuraa, onko enkooderille annettu EOS
            boolean allOutputEncoded = false;

            MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();

            while (!allOutputEncoded) {
                // Syötä dataa dekooderille
                if (!allInputExtracted) {
                    int inputBufferId = videoDecoder.dequeueInputBuffer(TIMEOUT_USEC);
                    if (inputBufferId >= 0) {
                        ByteBuffer inputBuffer = videoDecoder.getInputBuffer(inputBufferId);
                        int sampleSize = videoExtractor.readSampleData(inputBuffer, 0);
                        if (sampleSize < 0) {
                            videoDecoder.queueInputBuffer(inputBufferId, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            allInputExtracted = true;
                            Log.d(TAG, "Video Extractor: EOS queued to decoder");
                        } else {
                            videoDecoder.queueInputBuffer(inputBufferId, 0, sampleSize, videoExtractor.getSampleTime(), 0);
                            videoExtractor.advance();
                        }
                    }
                }

                // Hae dataa dekooderilta ja syötä enkooderille
                if (!allEncoderInputEOS) { // Jatka vain, jos enkooderille ei ole vielä annettu EOS-signaalia
                    int decoderStatus = videoDecoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_USEC);
                    if (decoderStatus == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        // Ei mitään saatavilla juuri nyt
                    } else if (decoderStatus == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        MediaFormat newFormat = videoDecoder.getOutputFormat();
                        Log.d(TAG, "Video Decoder: output format changed to: " + newFormat);
                        // Tässä voit tarkistaa dekooderin todellisen output-väriavaruuden (newFormat.getInteger(MediaFormat.KEY_COLOR_FORMAT))
                        // ja varmistaa, että enkooderin input-väriavaruus (asetettu videoOutputFormat:ssa) on yhteensopiva.
                        // Jos ne eivät ole, tarvitaan väriavaruusmuunnos, mikä on monimutkaista.
                        // Yleensä COLOR_FormatYUV420Flexible auttaa tässä.
                    } else if (decoderStatus >= 0) { // Dataa saatavilla dekooderilta
                        ByteBuffer decodedDataBuffer = videoDecoder.getOutputBuffer(decoderStatus);
                        if (decodedDataBuffer == null) {
                            throw new RuntimeException("decoderOutputBuffer " + decoderStatus + " was null");
                        }

                        if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            Log.d(TAG, "Video Decoder: EOS received. Signaling encoder EOS.");
                            videoEncoder.signalEndOfInputStream();
                            allEncoderInputEOS = true; // Merkitse, että EOS on lähetetty enkooderille
                            allInputDecodedEOS = true; // Myös dekooderin output on päättynyt
                        } else if (bufferInfo.size > 0) {
                            int encoderInputBufferId = videoEncoder.dequeueInputBuffer(TIMEOUT_USEC);
                            if (encoderInputBufferId >= 0) {
                                ByteBuffer encoderInputBuffer = videoEncoder.getInputBuffer(encoderInputBufferId);
                                encoderInputBuffer.clear();
                                // Varmista, että kopioit vain bufferInfo.size verran dataa
                                decodedDataBuffer.position(bufferInfo.offset);
                                decodedDataBuffer.limit(bufferInfo.offset + bufferInfo.size);
                                encoderInputBuffer.put(decodedDataBuffer);

                                // Käytä dekooderilta saatua presentation timea
                                videoEncoder.queueInputBuffer(encoderInputBufferId, 0, bufferInfo.size, bufferInfo.presentationTimeUs, 0);
                                Log.d(TAG, "Decoder output to Encoder input: size=" + bufferInfo.size + " PT=" + bufferInfo.presentationTimeUs);

                            } else {
                                Log.v(TAG, "Encoder input buffer not available yet.");
                            }
                        }
                        videoDecoder.releaseOutputBuffer(decoderStatus, false); // Vapauta dekooderin puskuri
                    }
                }


                // Hae dataa enkooderilta ja kirjoita muxeriin
                int encoderStatus = videoEncoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_USEC);
                if (encoderStatus == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    // Ei mitään saatavilla juuri nyt
                } else if (encoderStatus == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat newFormat = videoEncoder.getOutputFormat();
                    Log.d(TAG, "Video Encoder: output format changed to " + newFormat);
                    if (videoOutputTrackIndex == -1) {
                        videoOutputTrackIndex = muxer.addTrack(newFormat);
                        if (!muxerStarted) {
                            muxer.start();
                            muxerStarted = true;
                            Log.d(TAG, "Muxer started.");
                        }
                    }
                } else if (encoderStatus >= 0) { // Dataa saatavilla enkooderilta
                    ByteBuffer encodedData = videoEncoder.getOutputBuffer(encoderStatus);
                    if (encodedData == null) {
                        throw new RuntimeException("encoderOutputBuffer " + encoderStatus + " was null");
                    }

                    if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                        // Codec config data, älä kirjoita muxeriin näin, se on jo formaatissa
                        Log.d(TAG, "Video Encoder: CODEC_CONFIG buffer received, ignoring for muxer.writeSampleData");
                        bufferInfo.size = 0;
                    }

                    if (bufferInfo.size != 0) {
                        if (!muxerStarted) {
                            throw new RuntimeException("Muxer not started before writing sample data.");
                        }
                        encodedData.position(bufferInfo.offset);
                        encodedData.limit(bufferInfo.offset + bufferInfo.size);
                        muxer.writeSampleData(videoOutputTrackIndex, encodedData, bufferInfo);
                        Log.d(TAG, "Muxer: wrote " + bufferInfo.size + " bytes for video. PT=" + bufferInfo.presentationTimeUs);
                    }

                    videoEncoder.releaseOutputBuffer(encoderStatus, false);

                    if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        allOutputEncoded = true;
                        Log.d(TAG, "Video Encoder: EOS received from encoder output.");
                    }
                }
                // Lisäys: Jos dekooderi on antanut kaiken ja enkooderi on saanut kaiken,
                // mutta enkooderin output ei ole vielä antanut EOS:ää, jatka vain enkooderin outputin odottamista.
                if (allInputDecodedEOS && allEncoderInputEOS && !allOutputEncoded) {
                    // Ei tarvitse enää syöttää dekooderille tai dekooderilta enkooderille
                    // Keskity vain enkooderin outputtiin
                }


            } // end while (!allOutputEncoded)

        } catch (IllegalStateException | IllegalArgumentException e) {
            Log.e(TAG, "Media API error in performVideoCrop: " + e.getMessage(), e);
            if (e instanceof MediaCodec.CodecException) {
                Log.e(TAG, "CodecException Diagnostic Info: " + ((MediaCodec.CodecException) e).getDiagnosticInfo());
            }
            throw e; // Heitä uudelleen, jotta se napataan ylemmällä tasolla
        } finally {
            Log.d(TAG, "Releasing resources...");
            try {
                if (videoDecoder != null) {
                    try {
                        videoDecoder.stop();
                    } catch (IllegalStateException e) {
                        Log.w(TAG, "videoDecoder.stop() failed: " + e.getMessage());
                    }
                    videoDecoder.release();
                    Log.d(TAG, "VideoDecoder released.");
                }
            } catch (Exception e) { // Vangitse erikseen, jotta yhden virhe ei estä muita
                Log.e(TAG, "Error releasing videoDecoder", e);
            }

            try {
                if (videoEncoder != null) {
                    try {
                        videoEncoder.stop();
                    } catch (IllegalStateException e) {
                        Log.w(TAG, "videoEncoder.stop() failed: " + e.getMessage());
                    }
                    videoEncoder.release();
                    Log.d(TAG, "VideoEncoder released.");
                }
            } catch (Exception e) {
                Log.e(TAG, "Error releasing videoEncoder", e);
            }

            try {
                if (videoExtractor != null) {
                    videoExtractor.release();
                    Log.d(TAG, "VideoExtractor released.");
                }
            } catch (Exception e) {
                Log.e(TAG, "Error releasing videoExtractor", e);
            }

            try {
                if (muxer != null) {
                    if (muxerStarted) {
                        try {
                            muxer.stop();
                            Log.d(TAG, "Muxer stopped.");
                        } catch (IllegalStateException e) {
                            Log.w(TAG, "Muxer.stop() failed (already stopped or not started?): " + e.getMessage());
                        }
                    }
                    muxer.release();
                    Log.d(TAG, "Muxer released.");
                }
            } catch (Exception e) {
                Log.e(TAG, "Error releasing muxer", e);
            }
        }

    }


    // copyFormatKey-metodit (pidä ne ennallaan, jos niitä käytetään)
    // Tässä versiossa niitä ei enää kutsuta, koska asetamme formaatit suoraan.
    // Voit poistaa ne, jos et käytä niitä muualla.

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        Log.e(TAG, "Error: " + message);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdownNow();
        }
        if (videoView != null) {
            videoView.stopPlayback();
        }
    }
}
