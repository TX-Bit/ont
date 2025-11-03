package com.example.ont;

import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


// Tämä luokka muuttaa videot kuviksi

public class VideoToFrames {

    public static File[] extractFrames(Context context, String videoPath) throws IOException {
        List<File> savedFrames = new ArrayList<>();
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();

        try {
            retriever.setDataSource(videoPath);
            String durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            assert durationStr != null;
            long durationMs = Long.parseLong(durationStr);  // haetaan videon kesto millisekunteina
            long frameInterval = 200; // 1 kuva 200 ms välein

            for (long t = 0; t < durationMs; t += frameInterval) {
                Bitmap bitmap = retriever.getFrameAtTime(t * 1000, MediaMetadataRetriever.OPTION_CLOSEST); //getFrameAtTime ottaa nanosekunteja
                if (bitmap != null) {
                    File frameFile = saveBitmap(context, bitmap, "frame_" + t + ".jpg");
                    if (frameFile != null) {
                        savedFrames.add(frameFile);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            Log.e("VideoToFrames", "Error generating frames: " + e.getMessage());
        } finally {
            retriever.release();
        }

        return savedFrames.toArray(new File[0]);
    }

    private static File saveBitmap(Context context, Bitmap bitmap, String fileName) {
        File outputDir = new File(context.getExternalFilesDir(null), "ExtractedFrames");
        if (!outputDir.exists()) {
            if (!outputDir.mkdirs()) {
                Log.e("VideoToFrames", "Error creating directory: " + outputDir.getAbsolutePath());
                return null;
            }
        }

        File outFile = new File(outputDir, fileName);
        try (FileOutputStream out = new FileOutputStream(outFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
            return outFile;
        } catch (IOException e) {
            e.printStackTrace();
            Log.e("VideoToFrames", "Save failed " + fileName);
            return null;
        }
    }
}
