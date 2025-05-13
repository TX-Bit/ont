package com.example.ont;

import static androidx.constraintlayout.helper.widget.MotionEffect.TAG;

import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class VideoToFrames {


        public static void extractFrames(java.lang.String videoPath) throws IOException {

            File videoFile = new File(videoPath);
            if (!videoFile.exists()) {
                Log.e(TAG, "Video file does not exist at: " + videoPath);

                return;
            }

            MediaMetadataRetriever retriever = new MediaMetadataRetriever();
            try {
                retriever.setDataSource(videoPath);



            } catch (IllegalArgumentException e) {
                Log.e(TAG, "Error setting data source for MediaMetadataRetriever", e);
            } finally {
                retriever.release();
            }

        // Haetaan videon kesto
        String time = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
        long timeInMillisec = Long.parseLong(time); // ms
        long frameInterval = 1000; // Ota yksi frame per sekunti (1000 ms)

        for (long t = 0; t < timeInMillisec; t += frameInterval) {
            Bitmap bitmap = retriever.getFrameAtTime(t * 1000, MediaMetadataRetriever.OPTION_CLOSEST);
            if (bitmap != null) {
                saveBitmap(bitmap, "frame_" + t + ".jpg");
            }
        }

        retriever.release();
    }

    private static void saveBitmap(Bitmap bitmap, String fileName) {
        File outputDir = new File(Environment.getExternalStorageDirectory(), "ExtractedFrames");
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }

        File outFile = new File(outputDir, fileName);
        try (FileOutputStream out = new FileOutputStream(outFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
            Log.d("VideoToFrames", "Saved: " + outFile.getAbsolutePath());
        } catch (Exception e) {
            e.printStackTrace();
            Log.e("VideoToFrames", "Error saving frame: " + e.getMessage());
        }
    }
}
